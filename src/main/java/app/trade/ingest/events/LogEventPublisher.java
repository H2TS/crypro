package app.trade.ingest.events;

import org.slf4j.Logger; import org.slf4j.LoggerFactory;
import java.util.Map;

public class LogEventPublisher implements EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(LogEventPublisher.class);
    @Override public void publish(String topic, Map<String, Object> payload) {
        log.info("EVENT {} {}", topic, payload);
    }
}