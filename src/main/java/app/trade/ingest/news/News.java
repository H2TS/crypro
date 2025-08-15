package app.trade.ingest.news;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;

@Entity @Table(name = "news")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class News {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false) private String source;
    private String sourceId;

    @Column(nullable = false) private String url;
    @Column(name="url_hash", nullable = false, unique = true) private String urlHash;

    @Column(name="published_at", nullable = false) private Instant publishedAt;
    @Column(name="collected_at", nullable = false) private Instant collectedAt;

    private String lang;

    @Column(nullable = false) private String title;
    @Column(columnDefinition = "text") private String body;

    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb")
    private List<String> symbols;

    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb")
    private List<String> tags;

    @JdbcTypeCode(SqlTypes.JSON) @Column(name="raw_payload", columnDefinition = "jsonb")
    private Object rawPayload;
}