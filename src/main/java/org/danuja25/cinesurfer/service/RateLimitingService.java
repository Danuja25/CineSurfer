package org.danuja25.cinesurfer.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RateLimitingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RateLimitingService.class);

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final long imdbRequestsPerMinute;
    private final long imdbBurstCapacity;
    private final long ytsRequestsPerMinute;
    private final long ytsBurstCapacity;

    public RateLimitingService(
            @Value("${cinesurfer.rate-limiting.imdb.requests-per-minute:10}") long imdbRequestsPerMinute,
            @Value("${cinesurfer.rate-limiting.imdb.burst-capacity:5}") long imdbBurstCapacity,
            @Value("${cinesurfer.rate-limiting.yts.requests-per-minute:20}") long ytsRequestsPerMinute,
            @Value("${cinesurfer.rate-limiting.yts.burst-capacity:10}") long ytsBurstCapacity) {
        this.imdbRequestsPerMinute = imdbRequestsPerMinute;
        this.imdbBurstCapacity = imdbBurstCapacity;
        this.ytsRequestsPerMinute = ytsRequestsPerMinute;
        this.ytsBurstCapacity = ytsBurstCapacity;
    }

    public Bucket createBucketForHost(String host) {
        if ("imdb.com".equalsIgnoreCase(host)) {
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, imdbBurstCapacity),
                    Refill.greedy(Math.max(1, imdbRequestsPerMinute), Duration.ofMinutes(1)));
            LOGGER.debug("Created IMDb rate limiter: {} requests/min, burst: {}",
                        imdbRequestsPerMinute, imdbBurstCapacity);
            return Bucket.builder().addLimit(limit).build();
        } else if ("yts.mx".equalsIgnoreCase(host)) {
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, ytsBurstCapacity),
                    Refill.greedy(Math.max(1, ytsRequestsPerMinute), Duration.ofMinutes(1)));
            LOGGER.debug("Created YTS rate limiter: {} requests/min, burst: {}",
                        ytsRequestsPerMinute, ytsBurstCapacity);
            return Bucket.builder().addLimit(limit).build();
        }
        // Default rate limit for other hosts
        Bandwidth defaultLimit = Bandwidth.classic(10, Refill.greedy(10, Duration.ofMinutes(1)));
        return Bucket.builder().addLimit(defaultLimit).build();
    }

    /**
     * Try to consume a token from the bucket for the given host.
     * Returns immediately if token not available.
     */
    public boolean tryConsume(String host) {
        Bucket bucket = buckets.computeIfAbsent(host, this::createBucketForHost);
        boolean consumed = bucket.tryConsume(1);

        if (!consumed) {
            LOGGER.warn("Rate limit exceeded for host: {}", host);
            recordRateLimitHit(host);
        } else {
            recordRequest(host);
        }

        return consumed;
    }

    /**
     * Record metrics for rate limit tracking
     */
    private void recordRateLimitHit(String host) {
        // Metrics will be recorded by aspect or explicit metrics service
        LOGGER.debug("Rate limit hit recorded for: {}", host);
    }

    /**
     * Record successful request
     */
    private void recordRequest(String host) {
        LOGGER.trace("Request recorded for: {}", host);
    }

    /**
     * Try to consume a token, waiting up to the specified duration if necessary.
     * Returns true if token was consumed, false if timeout occurred.
     */
    public boolean tryConsumeWithWait(String host, Duration maxWait) {
        Bucket bucket = buckets.computeIfAbsent(host, this::createBucketForHost);

        try {
            boolean consumed = bucket.asBlocking().tryConsume(1, maxWait);

            if (!consumed) {
                LOGGER.warn("Rate limit exceeded for host: {} (waited {})", host, maxWait);
            }

            return consumed;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.error("Interrupted while waiting for rate limit token for host: {}", host);
            return false;
    }
}

    /**
     * Get the number of tokens available in the bucket for the given host.
     */
    public long getAvailableTokens(String host) {
        Bucket bucket = buckets.get(host);
        if (bucket == null) {
            return createBucketForHost(host).getAvailableTokens();
        }
        return bucket.getAvailableTokens();
    }

    /**
     * Reset the bucket for a given host (useful for testing).
     */
    public void resetBucket(String host) {
        buckets.remove(host);
        LOGGER.info("Reset rate limiter for host: {}", host);
    }
}