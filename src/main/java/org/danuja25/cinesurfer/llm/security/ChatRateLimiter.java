package org.danuja25.cinesurfer.llm.security;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-user rate limiter for the chat endpoint.
 * Uses Bucket4j to enforce configurable requests-per-minute with burst capacity,
 * keyed by the authenticated user's identity (JWT subject).
 */
@Component
public class ChatRateLimiter {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChatRateLimiter.class);

    private final Map<String, Bucket> userBuckets = new ConcurrentHashMap<>();
    private final ChatSecurityConfig config;

    public ChatRateLimiter(ChatSecurityConfig config) {
        this.config = config;
    }

    /**
     * Try to consume one token for the given user.
     *
     * @param userId the authenticated user's identifier (JWT subject)
     * @return true if the request is allowed, false if rate-limited
     */
    public boolean tryConsume(String userId) {
        Bucket bucket = userBuckets.computeIfAbsent(userId, this::createBucket);
        boolean consumed = bucket.tryConsume(1);

        if (!consumed) {
            LOGGER.warn("Chat rate limit exceeded for user: {}", userId);
        }

        return consumed;
    }

    /**
     * Get the number of remaining tokens for a user.
     */
    public long getAvailableTokens(String userId) {
        Bucket bucket = userBuckets.get(userId);
        return bucket != null ? bucket.getAvailableTokens() : config.getRateLimitBurstCapacity();
    }

    private Bucket createBucket(String userId) {
        Bandwidth limit = Bandwidth.classic(
                Math.max(1, config.getRateLimitBurstCapacity()),
                Refill.greedy(
                        Math.max(1, config.getRateLimitRequestsPerMinute()),
                        Duration.ofMinutes(1)));
        LOGGER.debug("Created chat rate limiter for user {}: {}/min, burst: {}",
                userId, config.getRateLimitRequestsPerMinute(), config.getRateLimitBurstCapacity());
        return Bucket.builder().addLimit(limit).build();
    }
}
