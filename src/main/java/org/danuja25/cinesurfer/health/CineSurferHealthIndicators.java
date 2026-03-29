package org.danuja25.cinesurfer.health;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component
class ImdbHealthIndicator implements HealthIndicator {

    @Override
    public Health health() {
        try {
            Document doc = Jsoup.connect("https://www.imdb.com/")
                    .timeout(5000)
                    .get();
            if (doc != null) {
                return Health.up()
                        .withDetail("imdb", "accessible")
                        .withDetail("response_time", "< 5s")
                        .build();
            }
        } catch (Exception e) {
            return Health.down()
                    .withDetail("imdb", "unreachable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
        return Health.unknown().withDetail("imdb", "unknown").build();
    }
}

@Component
class DatabaseHealthIndicator implements HealthIndicator {

    private final FlixRepository flixRepository;

    public DatabaseHealthIndicator(FlixRepository flixRepository) {
        this.flixRepository = flixRepository;
    }

    @Override
    public Health health() {
        try {
            long count = flixRepository.count();
            return Health.up()
                    .withDetail("database", "accessible")
                    .withDetail("flix_count", count)
                    .build();
        } catch (Exception e) {
            return Health.down()
                    .withDetail("database", "unreachable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
