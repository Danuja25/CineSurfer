package org.danuja25.cinesurfer.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitingServiceTest {

    private RateLimitingService rateLimitingService;

    @BeforeEach
    void setUp() {
        // Create service with test configuration
        rateLimitingService = new RateLimitingService(
                10, // 10 requests per minute for IMDb
                5, // burst capacity of 5
                20, // 20 requests per minute for YTS
                10, // burst capacity of 10
                30, // 30 requests per second for TMDB
                10 // burst capacity of 10 for TMDB
        );
    }

    @Test
    void testBasicRateLimiting() {
        // Should allow burst capacity number of requests
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimitingService.tryConsume("imdb.com"),
                    "Request " + (i + 1) + " should be allowed");
        }

        // Next request should be denied (burst capacity exceeded)
        assertFalse(rateLimitingService.tryConsume("imdb.com"),
                "Request beyond burst capacity should be denied");
    }

    @Test
    void testDifferentHostsHaveIndependentLimits() {
        // Consume all IMDb tokens
        for (int i = 0; i < 5; i++) {
            rateLimitingService.tryConsume("imdb.com");
        }

        // YTS should still have tokens available
        assertTrue(rateLimitingService.tryConsume("yts.mx"),
                "YTS should have independent rate limit");
    }

    @Test
    void testTryConsumeWithWait() throws InterruptedException {
        // Consume all burst tokens
        for (int i = 0; i < 5; i++) {
            rateLimitingService.tryConsume("imdb.com");
        }

        // Wait for token - should succeed after refill
        long startTime = System.currentTimeMillis();
        boolean consumed = rateLimitingService.tryConsumeWithWait("imdb.com", Duration.ofSeconds(10));
        long elapsedTime = System.currentTimeMillis() - startTime;

        assertTrue(consumed, "Should eventually get a token");
        assertTrue(elapsedTime >= 5000, "Should have waited for refill");
    }

    @Test
    void testConcurrentAccess() throws InterruptedException {
        int threadCount = 20;
        int requestsPerThread = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < requestsPerThread; j++) {
                        if (rateLimitingService.tryConsume("imdb.com")) {
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                        Thread.sleep(10);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        // Should allow burst capacity, rest should fail
        assertEquals(5, successCount.get(), "Should allow exactly burst capacity");
        assertTrue(failureCount.get() > 0, "Should deny requests beyond burst capacity");
    }

    @Test
    void testGetAvailableTokens() {
        long initialTokens = rateLimitingService.getAvailableTokens("imdb.com");
        assertEquals(5, initialTokens, "Should start with burst capacity tokens");

        rateLimitingService.tryConsume("imdb.com");
        long afterOneConsume = rateLimitingService.getAvailableTokens("imdb.com");
        assertEquals(4, afterOneConsume, "Should have one less token");
    }

    @Test
    void testResetBucket() {
        // Consume all tokens
        for (int i = 0; i < 5; i++) {
            rateLimitingService.tryConsume("imdb.com");
        }

        assertFalse(rateLimitingService.tryConsume("imdb.com"),
                "Should be rate limited");

        // Reset bucket
        rateLimitingService.resetBucket("imdb.com");

        // Should be able to consume again
        assertTrue(rateLimitingService.tryConsume("imdb.com"),
                "Should work after reset");
    }

    @Test
    void testYtsRateLimitIsHigher() {
        // IMDb burst capacity is 5
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimitingService.tryConsume("imdb.com"));
        }
        assertFalse(rateLimitingService.tryConsume("imdb.com"));

        // YTS burst capacity is 10
        for (int i = 0; i < 10; i++) {
            assertTrue(rateLimitingService.tryConsume("yts.mx"),
                    "YTS request " + (i + 1) + " should succeed");
        }
        assertFalse(rateLimitingService.tryConsume("yts.mx"),
                "YTS request 11 should fail");
    }

    @Test
    void testTokenRefill() throws InterruptedException {
        // Consume all tokens
        for (int i = 0; i < 5; i++) {
            rateLimitingService.tryConsume("imdb.com");
        }

        // Should be rate limited
        assertFalse(rateLimitingService.tryConsume("imdb.com"));

        // Wait for refill (10 requests per minute = 6 seconds per request)
        Thread.sleep(7000);

        // Should have at least one token now
        assertTrue(rateLimitingService.tryConsume("imdb.com"),
                "Should have refilled token");
    }
}