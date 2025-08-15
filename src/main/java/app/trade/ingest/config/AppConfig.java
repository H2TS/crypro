package app.trade.ingest.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

@Configuration
@EnableConfigurationProperties({AppProps.class})
public class AppConfig {
    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    @Bean
    WebClient webClient(AppProps props) {
        String base = props.bybit() != null && props.bybit().restBaseUrl() != null && !props.bybit().restBaseUrl().isBlank()
                ? props.bybit().restBaseUrl()
                : "https://api.bybit.com"; // ✅ фолбэк

        log.info("Bybit REST baseUrl = {}", base);

        HttpClient http = HttpClient.create().followRedirect(true);

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(http))
                .baseUrl(base) // 🔑 теперь относительные пути будут работать
                .defaultHeader("User-Agent", "MarketIngestBot/1.0 (+https://example.local)")
                .build();
    }
}