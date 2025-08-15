package app.trade.ingest.domain;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "klines")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Kline {

    @EmbeddedId
    private KlineId id;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal open;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal high;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal low;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal close;

    @Column(nullable = false, precision = 38, scale = 18)
    private BigDecimal volume;

    @Column(name = "close_time", nullable = false)
    private Instant closeTime;

    @Column(name = "trades_count")
    private Long tradesCount;

    /* Удобный фабричный метод */
    public static Kline of(String symbol, String interval, Instant openTime,
                           BigDecimal open, BigDecimal high, BigDecimal low, BigDecimal close,
                           BigDecimal volume, Instant closeTime, Long tradesCount) {
        return Kline.builder()
                .id(new KlineId(symbol, interval, openTime))
                .open(open).high(high).low(low).close(close)
                .volume(volume).closeTime(closeTime).tradesCount(tradesCount)
                .build();
    }
}