package app.trade.ingest.news;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
public interface NewsRepository extends JpaRepository<News, Long> {

    @Transactional
    @Modifying
    @Query(value = """
            insert into news(
                source, source_id, url, url_hash,
                published_at, collected_at, lang, title, body,
                symbols, tags, raw_payload
            )
            values (
                :source, :sourceId, :url, :urlHash,
                :publishedAt, :collectedAt, :lang, :title, :body,
                cast(:symbols as jsonb), cast(:tags as jsonb), cast(:rawPayload as jsonb)
            )
            on conflict (url_hash) do nothing
            """, nativeQuery = true)
    int upsert(String source, String sourceId, String url, String urlHash,
               Instant publishedAt, Instant collectedAt, String lang,
               String title, String body, String symbols, String tags, String rawPayload);

    @Query(value = "select id from news where url_hash = :urlHash", nativeQuery = true)
    Long findIdByUrlHash(String urlHash);
}