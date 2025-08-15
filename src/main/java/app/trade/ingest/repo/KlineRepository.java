package app.trade.ingest.repo;

import app.trade.ingest.domain.Kline;
import app.trade.ingest.domain.KlineId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

public interface KlineRepository extends JpaRepository<Kline, KlineId> {

    @Query(value = "select max(open_time) from klines where symbol=:symbol and interval=:interval", nativeQuery = true)
    Instant maxOpenTime(@Param("symbol") String symbol, @Param("interval") String interval);

    @Transactional
    @Modifying
    @Query(value = """
    insert into klines(symbol, interval, open_time, open, high, low, close, volume, close_time, trades_count)
    values (:symbol, :interval, :open_time, :open, :high, :low, :close, :volume, :close_time, :trades_count)
    on conflict (symbol, interval, open_time) do update set
      open=excluded.open, high=excluded.high, low=excluded.low, close=excluded.close,
      volume=excluded.volume, close_time=excluded.close_time, trades_count=excluded.trades_count
    """, nativeQuery = true)
    void upsertKline(@Param("symbol") String symbol,
                     @Param("interval") String interval,
                     @Param("open_time") Instant openTime,
                     @Param("open") java.math.BigDecimal open,
                     @Param("high") java.math.BigDecimal high,
                     @Param("low") java.math.BigDecimal low,
                     @Param("close") java.math.BigDecimal close,
                     @Param("volume") java.math.BigDecimal volume,
                     @Param("close_time") Instant closeTime,
                     @Param("trades_count") Long tradesCount);
}
