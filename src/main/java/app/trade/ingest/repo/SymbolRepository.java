package app.trade.ingest.repo;

import app.trade.ingest.domain.Symbol;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface SymbolRepository extends JpaRepository<Symbol, String> {
    @Transactional
    @Modifying
    @Query(value = """
      insert into symbols(symbol, base_asset, quote_asset)
      values (:symbol, :base, :quote)
      on conflict (symbol) do nothing
      """, nativeQuery = true)
    void upsert(String symbol, String base, String quote);
}