package app.trade.ingest.news;

import app.trade.ingest.events.EventPublisher;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.HttpProtocol;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static app.trade.ingest.news.NewsUtil.*;

@Service
@EnableScheduling
public class NewsIngestService {
    private static final Logger log = LoggerFactory.getLogger(NewsIngestService.class);

    private final WebClient http;
    private final NewsProps props;
    private final NewsRepository repo;
    private final EventPublisher events;

    private static final Set<String> XML_TYPES = Set.of(
            "application/rss+xml", "application/atom+xml", "application/xml", "text/xml"
    );

    public NewsIngestService(NewsProps props, NewsRepository repo, EventPublisher events) {
        this.props = props;
        this.repo = repo;
        this.events = events;

        HttpClient httpClient = HttpClient.create()
                .protocol(HttpProtocol.HTTP11)
                .followRedirect(true)
                .compress(true)
                .responseTimeout(Duration.ofSeconds(20))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new io.netty.handler.timeout.ReadTimeoutHandler(20))
                        .addHandlerLast(new io.netty.handler.timeout.WriteTimeoutHandler(20)));

        this.http = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) MarketIngestBot/1.0")
                .defaultHeader("Accept", "application/rss+xml, application/atom+xml, application/xml;q=0.9, text/xml;q=0.8, */*;q=0.5")
                .build();
    }

    @Scheduled(cron = "${app.news.schedule.cron:0 */5 * * * *}")
    public void scheduledFetch() {
        fetchOnce();
    }

    public void fetchOnce() {
        for (NewsProps.Source src : props.sources()) {
            try {
                log.info("news: fetching source={} url={}", src.id(), src.url());
                SyndFeed feed = fetchFeed(src.url());
                @SuppressWarnings("unchecked")
                List<SyndEntry> entries = (List<SyndEntry>) feed.getEntries();

                int inserted = 0;
                for (SyndEntry e : entries) {
                    String title = e.getTitle();
                    String link = e.getLink();
                    Instant published = e.getPublishedDate() != null ? e.getPublishedDate().toInstant() : null;
                    Instant collected = Instant.now();

                    String sourceId = sha256(link);
                    String urlHash = sha256(link);
                    String lang = "en";
                    String body = e.getDescription() != null ? htmlToText(e.getDescription().getValue()) : "";
                    var symsList = extractSymbols(title + " " + body, src.defaultSymbols());
                    String symbols = toJsonArray(symsList);
                    String tags = "[]";
                    String rawPayload = "{}";

                    // upsert -> rows affected (0 или 1)
                    int rows = repo.upsert(
                            src.id(),
                            sourceId,
                            link,
                            urlHash,
                            published,
                            collected,
                            lang,
                            title,
                            body,
                            symbols,
                            tags,
                            rawPayload
                    );

                    if (rows > 0) {
                        // берём id для события
                        Long id = repo.findIdByUrlHash(urlHash);
                        if (id != null) {
                            events.publish(
                                    "market.news.upserted",
                                    newsEventMap(id, src.id(), title, link, published, symsList)
                            );
                        }
                        inserted++;
                    }
                }
                log.info("news: source={} entries={} inserted={}", src.id(), entries.size(), inserted);
            } catch (Exception ex) {
                log.warn("news: source={} failed: {}", src.id(), ex.toString());
            }
        }
    }

    // ================= загрузка и парсинг фида =================

    private SyndFeed fetchFeed(String url) throws Exception {
        String bodyUtf8;
        try {
            bodyUtf8 = fetchBodyViaWebClient(url);
        } catch (Exception webClientErr) {
            log.warn("WebClient fetch failed for {}: {} — trying Jsoup fallback", url, webClientErr.toString());
            bodyUtf8 = fetchBodyViaJsoup(url);
        }

        String head = bodyUtf8.trim();
        if (head.startsWith("\uFEFF")) head = head.substring(1);

        // некоторые источники отдают text/html, поэтому проверяем по содержимому
        if (!head.startsWith("<")) {
            String sample = head.length() > 200 ? head.substring(0, 200) : head;
            throw new IllegalStateException("Non-XML content head=" + sample.replaceAll("\\s+", " "));
        }

        try (var in = new ByteArrayInputStream(head.getBytes(StandardCharsets.UTF_8))) {
            return new SyndFeedInput().build(new XmlReader(in));
        }
    }

    private String fetchBodyViaWebClient(String url) {
        ResponseEntity<byte[]> resp = http.get()
                .uri(url)
                .retrieve()
                .toEntity(byte[].class)
                .retryWhen(Retry.backoff(2, Duration.ofMillis(400)).maxBackoff(Duration.ofSeconds(2)).jitter(0.3))
                .block(Duration.ofSeconds(25));

        if (resp == null) throw new IllegalStateException("No response from " + url);

        if (resp.getStatusCode().is3xxRedirection() && resp.getHeaders().getLocation() != null) {
            URI loc = resp.getHeaders().getLocation();
            log.info("Redirect {} -> {}", url, loc);
            return fetchBodyViaWebClient(loc.toString());
        }

        if (!resp.getStatusCode().is2xxSuccessful()) {
            throw new IllegalStateException("HTTP " + resp.getStatusCode() + " from " + url);
        }

        byte[] body = resp.getBody() != null ? resp.getBody() : new byte[0];
        return new String(body, StandardCharsets.UTF_8);
    }

    private String fetchBodyViaJsoup(String url) throws Exception {
        Connection.Response r = Jsoup.connect(url)
                .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) MarketIngestBot/1.0")
                .referrer("https://www.google.com/")
                .followRedirects(true)
                .ignoreContentType(true)
                .timeout(20_000)
                .execute();

        return r.body();
    }
}