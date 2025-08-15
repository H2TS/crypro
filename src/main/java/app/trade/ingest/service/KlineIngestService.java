package app.trade.ingest.service;

import app.trade.ingest.bybit.BybitRestClient;
import app.trade.ingest.events.EventPublisher;
import app.trade.ingest.config.AppProps;
import app.trade.ingest.repo.KlineRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@EnableScheduling
public class KlineIngestService {
    private static final Logger log = LoggerFactory.getLogger(KlineIngestService.class);

    private final BybitRestClient bybitRestClient;
    private final AppProps props;
    private final KlineRepository repo;
    private final EventPublisher events;

    public KlineIngestService(BybitRestClient bybitRestClient,
                              AppProps props,
                              KlineRepository repo,
                              EventPublisher events) {
        this.bybitRestClient = bybitRestClient;
        this.props = props;
        this.repo = repo;
        this.events = events;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void afterStartBackfill() {
        try {
            log.info("Starting initial backfill of Klines...");
            backfillInitial();
            log.info("Initial backfill completed.");
        } catch (Exception e) {
            log.warn("backfillInitial failed: {}", e.toString());
        }
    }

    public void backfillInitial() {
        for (String symbol : props.ingest().symbols()) {
            try {
                Instant end = Instant.now();
                Instant start = end.minusSeconds(props.ingest().backfillDays() * 86400L);

                log.info("Backfilling {} from {} to {}", symbol, start, end);

                // пример вызова REST клиента — адаптируй под свой BybitRestClient
                String category = props.bybit().category();
                String interval = props.bybit().defaultInterval();
                int limit = 200; // например

                // получаем и обрабатываем данные
                bybitRestClient.fetchKlines(category, symbol, interval,
                                start.toEpochMilli(), end.toEpochMilli(), limit)
                        .doOnNext(json -> {
                            // TODO: парс JSON → сохранить в repo → events.publish(...)
                        })
                        .block(); // блокируем, так как это инициализация
            } catch (Exception ex) {
                log.warn("Failed to backfill {}: {}", symbol, ex.getMessage());
            }
        }
    }

    @Scheduled(cron = "${app.news.schedule.cron}")
    public void scheduledCloseGap() {
        try {
            log.info("Running scheduled gap closer...");
            // TODO: реализация
        } catch (Exception e) {
            log.error("Gap closing failed: {}", e.getMessage(), e);
        }
    }
}