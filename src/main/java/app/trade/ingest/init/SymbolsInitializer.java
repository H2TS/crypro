package app.trade.ingest.init;

import app.trade.ingest.config.AppProps;
import app.trade.ingest.repo.SymbolRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

@Component
public class SymbolsInitializer {
    private final AppProps props;
    private final SymbolRepository repo;

    public SymbolsInitializer(AppProps props, SymbolRepository repo) {
        this.props = props;
        this.repo = repo;
    }

    @PostConstruct
    public void ensureSymbols() {
        // ожидаем формат типа BTCUSDT → base=BTC, quote=USDT
        for (String s : props.ingest().symbols()) {
            if (s != null && s.length() >= 6) {
                // простое разбиение: последние 4 — часто USDT/USDC, иначе делим пополам (при необходимости улучшишь)
                String quote = (s.endsWith("USDT") || s.endsWith("USDC")) ? s.substring(s.length() - 4) : s.substring(s.length() / 2);
                String base = s.substring(0, s.length() - quote.length());
                repo.upsert(s, base, quote);
            }
        }
    }
}