package org.danuja25.cinesurfer.health;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Custom health indicator for IMDB reachability.
 * Uses a non-blocking HTTP client with a strict timeout to avoid
 * blocking actuator health check threads.
 * <p>
 * Note: Spring Boot auto-configures DataSourceHealthIndicator
 * when starter-actuator + starter-data-jpa are on the classpath,
 * so a custom DatabaseHealthIndicator is unnecessary.
 */
@Slf4j
@Component
class ImdbHealthIndicator implements HealthIndicator {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .build();

    @Override
    public Health health() {
        long start = System.currentTimeMillis();
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.imdb.com/"))
                    .timeout(TIMEOUT)
                    .HEAD()
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            long elapsed = System.currentTimeMillis() - start;

            if (response.statusCode() < 400) {
                return Health.up()
                        .withDetail("imdb", "accessible")
                        .withDetail("response_time_ms", elapsed)
                        .build();
            } else {
                return Health.down()
                        .withDetail("imdb", "unexpected status: " + response.statusCode())
                        .withDetail("response_time_ms", elapsed)
                        .build();
            }
        } catch (Exception e) {
            log.warn("IMDB health check failed: {}", e.getMessage());
            return Health.down()
                    .withDetail("imdb", "unreachable")
                    .withDetail("error", e.getMessage())
                    .build();
        }
    }
}
