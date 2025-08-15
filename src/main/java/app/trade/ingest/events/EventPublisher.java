package app.trade.ingest.events;

import java.util.Map;

public interface EventPublisher {
    void publish(String topic, Map<String,Object> payload);
}