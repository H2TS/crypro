package app.trade.ingest.bybit;

import app.trade.ingest.config.AppProps;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;

@Component
public class BybitRestClient {
    private final WebClient http;

    public BybitRestClient(WebClient http, AppProps props) { this.http = http; }

    public Mono<String> fetchKlines(String category, String symbol, String interval,
                                    long startMs, long endMs, int limit){
        return http.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/v5/market/kline") // относительный путь
                        .queryParam("category", category)
                        .queryParam("symbol", symbol)
                        .queryParam("interval", interval)
                        .queryParam("start", startMs)
                        .queryParam("end", endMs)
                        .queryParam("limit", limit)
                        .build())
                .retrieve()
                .bodyToMono(String.class)
                .timeout(Duration.ofSeconds(15));
    }
}