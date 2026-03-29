package org.danuja25.cinesurfer.llm.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ChatRateLimiter}.
 */
class ChatRateLimiterTest {

    private ChatSecurityConfig config;
    private ChatRateLimiter rateLimiter;

    @BeforeEach
    void setUp() {
        config = new ChatSecurityConfig();
        config.setRateLimitRequestsPerMinute(5);
        config.setRateLimitBurstCapacity(3);
        rateLimiter = new ChatRateLimiter(config);
    }

    @Test
    void allowsRequestsWithinBurstCapacity() {
        String userId = "user-1";

        // Should allow up to burst capacity
        for (int i = 0; i < 3; i++) {
            assertTrue(rateLimiter.tryConsume(userId),
                    "Request " + (i + 1) + " should be allowed");
        }
    }

    @Test
    void rejectsRequestsExceedingBurstCapacity() {
        String userId = "user-2";

        // Exhaust burst capacity
        for (int i = 0; i < 3; i++) {
            rateLimiter.tryConsume(userId);
        }

        // Next request should be rate-limited
        assertFalse(rateLimiter.tryConsume(userId),
                "Request exceeding burst capacity should be rejected");
    }

    @Test
    void isolatesLimitsBetweenUsers() {
        String user1 = "user-a";
        String user2 = "user-b";

        // Exhaust user1's burst
        for (int i = 0; i < 3; i++) {
            rateLimiter.tryConsume(user1);
        }

        // user2 should still be able to make requests
        assertTrue(rateLimiter.tryConsume(user2),
                "User 2 should not be affected by User 1's rate limit");
    }

    @Test
    void reportsAvailableTokens() {
        String userId = "user-tokens";

        assertEquals(3, rateLimiter.getAvailableTokens(userId),
                "Should report full burst capacity for new user");

        rateLimiter.tryConsume(userId);
        assertEquals(2, rateLimiter.getAvailableTokens(userId),
                "Should report reduced tokens after consumption");
    }
}
