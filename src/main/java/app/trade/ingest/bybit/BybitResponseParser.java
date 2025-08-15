package app.trade.ingest.bybit;

import app.trade.ingest.domain.Kline;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@SuppressWarnings("unchecked")
public final class BybitResponseParser {
    private BybitResponseParser(){}

    public static List<Kline> parseKlines(String symbol, String interval, Map<?,?> json){
        // Ожидаем структуру: {"retCode":0, "result":{"list":[["1715235600000","62000","..."], ...]}}
        var result = (Map<String,Object>) json.get("result");
        if(result==null) return List.of();
        var list = (List<List<String>>) result.get("list");
        if(list==null) return List.of();
        List<Kline> out = new ArrayList<>(list.size());
        for (List<String> row : list) {
            Instant openTime = Instant.ofEpochMilli(Long.parseLong(row.get(0)));
            BigDecimal open = new BigDecimal(row.get(1));
            BigDecimal high = new BigDecimal(row.get(2));
            BigDecimal low  = new BigDecimal(row.get(3));
            BigDecimal close= new BigDecimal(row.get(4));
            BigDecimal volume = new BigDecimal(row.get(5));
            Instant closeTime = openTime; // по умолчанию, если нет отдельного поля
            Long trades = null;
            out.add(Kline.of(symbol, interval, openTime, open, high, low, close, volume, closeTime, trades));
        }
        return out;
    }
}