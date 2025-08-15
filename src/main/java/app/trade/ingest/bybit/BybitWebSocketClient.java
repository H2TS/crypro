package app.trade.ingest.bybit;

import app.trade.ingest.domain.Kline;
import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import org.springframework.web.reactive.socket.WebSocketMessage;
import org.springframework.web.reactive.socket.client.ReactorNettyWebSocketClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class BybitWebSocketClient {
    private static final Logger log = LoggerFactory.getLogger(BybitWebSocketClient.class);
    private final ReactorNettyWebSocketClient client = new ReactorNettyWebSocketClient();
    private final ObjectMapper om = new ObjectMapper();
    private final String wsUrl;

    public BybitWebSocketClient(String wsUrl){ this.wsUrl = wsUrl; }

    public Flux<Kline> subscribeKlines(String symbol, String interval){
        String intvCode = mapInterval(interval);
        String topic = "kline." + intvCode + "." + symbol;

        Sinks.Many<Kline> sink = Sinks.many().multicast().<Kline>onBackpressureBuffer();

        connectAndSubscribe(topic, symbol, interval, sink); // ← передаём символ/интервал явным аргументом
        return sink.asFlux();
    }

    private void connectAndSubscribe(String topic, String symbol, String interval, Sinks.Many<Kline> sink){
        client.execute(URI.create(wsUrl), session -> {
                    String sub = "{\"op\":\"subscribe\",\"args\":[\""+topic+"\"]}";
                    session.send(Flux.just(session.textMessage(sub))).subscribe();

                    return session.receive()
                            .map(WebSocketMessage::getPayloadAsText)
                            .doOnNext(txt -> {
                                try {
                                    JsonNode n = om.readTree(txt);
                                    if (!n.has("topic") || !n.get("topic").asText().startsWith("kline")) return;
                                    JsonNode dataArr = n.get("data");
                                    if (dataArr==null || !dataArr.isArray()) return;

                                    for (JsonNode d : dataArr) {
                                        // Берём symbol/interval ТОЛЬКО из подписки
                                        Instant openTime = Instant.ofEpochMilli(d.path("start").asLong());
                                        Kline k = Kline.of(
                                                symbol,
                                                interval,
                                                openTime,
                                                new BigDecimal(d.path("open").asText()),
                                                new BigDecimal(d.path("high").asText()),
                                                new BigDecimal(d.path("low").asText()),
                                                new BigDecimal(d.path("close").asText()),
                                                new BigDecimal(d.path("volume").asText()),
                                                Instant.ofEpochMilli(d.path("end").asLong()),
                                                null
                                        );
                                        sink.tryEmitNext(k);
                                    }
                                } catch (Exception e){
                                    log.warn("WS parse error: {}", e.toString());
                                }
                            })
                            .then();
                }).retryWhen(reactor.util.retry.Retry.backoff(100, Duration.ofSeconds(1)).jitter(0.3))
                .subscribe();
    }

    private String mapInterval(String interval){
        return switch (interval) {
            case "1m" -> "1"; case "3m" -> "3"; case "5m" -> "5";
            case "15m"->"15"; case "1h"->"60"; case "4h"->"240"; case "1d"->"D";
            default -> interval;
        };
    }
    private String normalizeInterval(String bybitInterval){
        return switch (bybitInterval) {
            case "1","3","5","15" -> bybitInterval + "m";
            case "60","240" -> (bybitInterval.equals("60") ? "1h":"4h");
            case "D" -> "1d";
            default -> bybitInterval;
        };
    }
}