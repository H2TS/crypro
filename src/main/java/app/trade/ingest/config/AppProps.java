package app.trade.ingest.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProps(BybitProps bybit,
                       IngestProps ingest,
                       NewsProps news) {

    public record BybitProps(
            String restBaseUrl,
            String wsUrl,
            String category,
            String defaultInterval
    ) {}

    public record IngestProps(
            List<String> symbols,
            String interval,
            int backfillDays,
            Schedule schedule
    ) {
        public record Schedule(String closeGapCron) {}
    }

    public record NewsProps(
            Schedule schedule,
            List<Source> sources
    ) {
        public record Schedule(String cron) {}
        public record Source(String id, String url, List<String> defaultSymbols) {}
    }
}