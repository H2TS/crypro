package app.trade.ingest.news;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.util.List;

@ConfigurationProperties(prefix = "app.news")
public record NewsProps(Schedule schedule, List<Source> sources){
    public record Schedule(@DefaultValue("0 */5 * * * *") String cron){}
    public record Source(String id, String url, @DefaultValue("[]") List<String> defaultSymbols){}
}