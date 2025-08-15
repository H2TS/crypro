package app.trade.ingest.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.time.Instant;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode
public class KlineId implements Serializable {
    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String interval; // '1m','1h','1d', ...

    @Column(name = "open_time", nullable = false)
    private Instant openTime;
}
