package app.trade.ingest.config;

import app.trade.ingest.bybit.BybitRestClient;
import app.trade.ingest.bybit.BybitWebSocketClient;
import app.trade.ingest.events.EventPublisher;
import app.trade.ingest.events.LogEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class ClientConfig {

    @Bean
    BybitRestClient bybitRestClient(WebClient webClient, AppProps props) {
        return new BybitRestClient(webClient, props);
    }

    @Bean
    BybitWebSocketClient bybitWebSocketClient(AppProps props) {
        return new BybitWebSocketClient(props.bybit().wsUrl());
    }

    @Bean
    EventPublisher eventPublisher() {
        return new LogEventPublisher();
    }
}