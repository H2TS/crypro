package app.trade.ingest.news;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NewsBeans {
    @Bean String newsCron(app.trade.ingest.news.NewsProps props){ return props.schedule().cron(); }
}