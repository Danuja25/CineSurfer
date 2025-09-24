package org.danuja25.cinesurfer.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Bucket4j;
import io.github.bucket4j.Refill;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class RateLimitingService {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final long imdbRequestsPerMinute;
    private final long imdbBurstCapacity;

    public RateLimitingService(
            @Value("${cinesurfer.rate-limiting.imdb.requests-per-minute:10}") long imdbRequestsPerMinute,
            @Value("${cinesurfer.rate-limiting.imdb.burst-capacity:5}") long imdbBurstCapacity) {
        this.imdbRequestsPerMinute = imdbRequestsPerMinute;
        this.imdbBurstCapacity = imdbBurstCapacity;
    }

    public Bucket createBucketForHost(String host) {
        if ("imdb.com".equalsIgnoreCase(host)) {
            Bandwidth limit = Bandwidth.classic(
                    Math.max(1, imdbBurstCapacity),
                    Refill.greedy(Math.max(1, imdbRequestsPerMinute), Duration.ofMinutes(1)));
            return Bucket4j.builder().addLimit(limit).build();
        }
        Bandwidth defaultLimit = Bandwidth.classic(10, Refill.greedy(10, Duration.ofMinutes(1)));
        return Bucket4j.builder().addLimit(defaultLimit).build();
    }

    public boolean tryConsume(String host) {
        return buckets.computeIfAbsent(host, this::createBucketForHost).tryConsume(1);
    }
}
