package org.danuja25.cinesurfer.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class RateLimitingService {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final long imdbRequestsPerMinute;
    private final long imdbBurstCapacity;
    private final long ytsRequestsPerMinute;
    private final long ytsBurstCapacity;
    private final long tmdbRequestsPerSecond;
    private final long tmdbBurstCapacity;

    public RateLimitingService(
            @Value("${cinesurfer.rate-limiting.imdb.requests-per-minute:10}") long imdbRequestsPerMinute,
            @Value("${cinesurfer.rate-limiting.imdb.burst-capacity:5}") long imdbBurstCapacity,
            @Value("${cinesurfer.rate-limiting.yts.requests-per-minute:20}") long ytsRequestsPerMinute,
            @Value("${cinesurfer.rate-limiting.yts.burst-capacity:10}") long ytsBurstCapacity,
            @Value("${cinesurfer.rate-limiting.tmdb.requests-per-second:30}") long tmdbRequestsPerSecond,
            @Value("${cinesurfer.rate-limiting.tmdb.burst-capacity:10}") long tmdbBurstCapacity) {
        this.imdbRequestsPerMinute = imdbRequestsPerMinute;
        this.imdbBurstCapacity = imdbBurstCapacity;
        this.ytsRequestsPerMinute = ytsRequestsPerMinute;
        this.ytsBurstCapacity = ytsBurstCapacity;
        this.tmdbRequestsPerSecond = tmdbRequestsPerSecond;
        this.tmdbBurstCapacity = tmdbBurstCapacity;
    }

    public Bucket createBucketForHost(String host) {
        if ("imdb.com".equalsIgnoreCase(host)) {
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, imdbBurstCapacity),
                    Refill.greedy(Math.max(1, imdbRequestsPerMinute), Duration.ofMinutes(1)));
            log.debug("Created IMDb rate limiter: {} requests/min, burst: {}",
                    imdbRequestsPerMinute, imdbBurstCapacity);
            return Bucket.builder().addLimit(limit).build();
        } else if ("yts.mx".equalsIgnoreCase(host)) {
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, ytsBurstCapacity),
                    Refill.greedy(Math.max(1, ytsRequestsPerMinute), Duration.ofMinutes(1)));
            log.debug("Created YTS rate limiter: {} requests/min, burst: {}",
                    ytsRequestsPerMinute, ytsBurstCapacity);
            return Bucket.builder().addLimit(limit).build();
        } else if ("api.themoviedb.org".equalsIgnoreCase(host)) {
            // TMDB has ~40 requests/second soft limit, we use configured value (default
            // 30/s) to be conservative
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, tmdbBurstCapacity),
                    Refill.greedy(Math.max(1, tmdbRequestsPerSecond), Duration.ofSeconds(1)));
            log.debug("Created TMDB rate limiter: {} requests/sec, burst: {}",
                    tmdbRequestsPerSecond, tmdbBurstCapacity);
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
            log.warn("Rate limit exceeded for host: {}", host);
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
        log.debug("Rate limit hit recorded for: {}", host);
    }

    /**
     * Record successful request
     */
    private void recordRequest(String host) {
        log.trace("Request recorded for: {}", host);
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
                log.warn("Rate limit exceeded for host: {} (waited {})", host, maxWait);
            }

            return consumed;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("Interrupted while waiting for rate limit token for host: {}", host);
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
        log.info("Reset rate limiter for host: {}", host);
    }
}