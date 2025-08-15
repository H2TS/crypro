package app.trade.ingest.news;

import org.jsoup.Jsoup;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

/**
 * Утилиты для новостного инжеста: хеши ссылок, парсинг дат, JSON-массивы для SQL,
 * извлечение символов из текста и упаковка событий для EventPublisher.
 */
public final class NewsUtil {
    private NewsUtil() {}

    // ====== ХЕШИ / ДАТЫ ======

    /** SHA-256 от произвольной строки (обычно URL) в hex. */
    public static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((s == null ? "" : s).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("sha256 failed", e);
        }
    }

    /** Преобразование java.util.Date -> Instant; если null, возвращает now(). */
    public static Instant toInstant(Date d) {
        return d == null ? Instant.now() : d.toInstant();
    }

    // ====== JSON-представления (строки) для вставки в jsonb через native SQL ======

    /** Превращает список строк в JSON-массив (например, ["BTC","ETH"]). */
    public static String toJsonArray(List<String> list) {
        if (list == null || list.isEmpty()) return "[]";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append('"').append(escapeJson(list.get(i))).append('"');
        }
        sb.append(']');
        return sb.toString();
    }

    /** Простейшее экранирование для JSON-строк. */
    private static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }

    // ====== ТЕКСТ / СИМВОЛЫ ======

    /** Удаляет HTML, приводит к trimmed plain text. */
    public static String htmlToText(String html) {
        if (html == null || html.isBlank()) return "";
        return Jsoup.parse(html).text().strip();
    }

    /**
     * Грубая эвристика: из текста вытаскивает упоминания кандидатов (например, ["BTC","ETH"]).
     * Сравнение регистронезависимое.
     */
    public static List<String> extractSymbols(String text, List<String> candidates) {
        if (text == null) text = "";
        String u = text.toUpperCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        if (candidates != null) {
            for (String c : candidates) {
                if (c == null) continue;
                String cu = c.toUpperCase(Locale.ROOT);
                if (u.contains(cu)) out.add(c);
            }
        }
        return out;
    }

    // ====== XML-предобработка (на случай BOM/пробелов в начале) ======

    /** Снимает BOM и триммит начало XML/HTML. */
    public static String normalizeXmlHead(String bodyUtf8) {
        if (bodyUtf8 == null) return "";
        String head = bodyUtf8.stripLeading();
        if (head.startsWith("\uFEFF")) head = head.substring(1);
        return head;
    }

    // ====== События ======

    /**
     * Упаковка данных новости в Map для EventPublisher.
     * topic пример: "news.ingested" или "market.news.upserted"
     */
    public static Map<String, Object> newsEventMap(Long id,
                                                   String source,
                                                   String title,
                                                   String url,
                                                   Instant publishedAt) {
        return newsEventMap(id, source, title, url, publishedAt, Collections.emptyList());
    }

    /** То же самое, но с символами. */
    public static Map<String, Object> newsEventMap(Long id,
                                                   String source,
                                                   String title,
                                                   String url,
                                                   Instant publishedAt,
                                                   List<String> symbols) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("schema_version", "1.0");
        m.put("id", id);
        m.put("source", nullToEmpty(source));
        m.put("url", nullToEmpty(url));
        m.put("title", nullToEmpty(title));
        m.put("published_at", publishedAt != null ? publishedAt.toString() : null);
        m.put("symbols", symbols == null ? Collections.emptyList() : symbols);
        return m;
    }

    private static String nullToEmpty(String s) { return s == null ? "" : s; }
}