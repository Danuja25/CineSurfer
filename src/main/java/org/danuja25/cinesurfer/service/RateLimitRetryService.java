package org.danuja25.cinesurfer.service;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

/**
 * Service for executing operations with Resilience4j patterns using annotations
 * Provides retry, circuit breaker, and rate limiting functionality
 */
@Slf4j
@Service
public class RateLimitRetryService {

    /**
     * Execute an IMDb operation with retry, circuit breaker, and rate limiting
     */
    @Retry(name = "imdb", fallbackMethod = "imdbFallback")
    @CircuitBreaker(name = "imdb", fallbackMethod = "imdbFallback")
    @RateLimiter(name = "imdb")
    public <T> T executeWithImdbRetry(Supplier<T> operation, String operationName) {
        log.debug("Executing IMDb operation: {}", operationName);
        T result = operation.get();
        log.debug("IMDb operation succeeded: {}", operationName);
        return result;
    }

    /**
     * Execute an IMDb operation with retry (void return)
     */
    @Retry(name = "imdb", fallbackMethod = "imdbVoidFallback")
    @CircuitBreaker(name = "imdb", fallbackMethod = "imdbVoidFallback")
    @RateLimiter(name = "imdb")
    public void executeWithImdbRetryVoid(Runnable operation, String operationName) {
        log.debug("Executing IMDb operation (void): {}", operationName);
        operation.run();
        log.debug("IMDb operation (void) succeeded: {}", operationName);
    }

    /**
     * Execute a YTS operation with retry, circuit breaker, and rate limiting
     */
    @Retry(name = "yts", fallbackMethod = "ytsFallback")
    @CircuitBreaker(name = "yts", fallbackMethod = "ytsFallback")
    @RateLimiter(name = "yts")
    public <T> T executeWithYtsRetry(Supplier<T> operation, String operationName) {
        log.debug("Executing YTS operation: {}", operationName);
        T result = operation.get();
        log.debug("YTS operation succeeded: {}", operationName);
        return result;
    }

    /**
     * Execute a YTS operation with retry (void return)
     */
    @Retry(name = "yts", fallbackMethod = "ytsVoidFallback")
    @CircuitBreaker(name = "yts", fallbackMethod = "ytsVoidFallback")
    @RateLimiter(name = "yts")
    public void executeWithYtsRetryVoid(Runnable operation, String operationName) {
        log.debug("Executing YTS operation (void): {}", operationName);
        operation.run();
        log.debug("YTS operation (void) succeeded: {}", operationName);
    }

    /**
     * Execute a TMDB operation with retry, circuit breaker, and rate limiting
     */
    @Retry(name = "tmdb", fallbackMethod = "tmdbFallback")
    @CircuitBreaker(name = "tmdb", fallbackMethod = "tmdbFallback")
    @RateLimiter(name = "tmdb")
    public <T> T executeWithTmdbRetry(Supplier<T> operation, String operationName) {
        log.debug("Executing TMDB operation: {}", operationName);
        T result = operation.get();
        log.debug("TMDB operation succeeded: {}", operationName);
        return result;
    }

    /**
     * Execute a TMDB operation with retry (void return)
     */
    @Retry(name = "tmdb", fallbackMethod = "tmdbVoidFallback")
    @CircuitBreaker(name = "tmdb", fallbackMethod = "tmdbVoidFallback")
    @RateLimiter(name = "tmdb")
    public void executeWithTmdbRetryVoid(Runnable operation, String operationName) {
        log.debug("Executing TMDB operation (void): {}", operationName);
        operation.run();
        log.debug("TMDB operation (void) succeeded: {}", operationName);
    }

    // Fallback methods - distinguish between circuit breaker open (expected) and
    // other errors
    private <T> T imdbFallback(Supplier<T> operation, String operationName, Exception e) {
        logFallbackError(operationName, "IMDb", e);
        return null;
    }

    private void imdbVoidFallback(Runnable operation, String operationName, Exception e) {
        logFallbackError(operationName, "IMDb", e);
    }

    private <T> T ytsFallback(Supplier<T> operation, String operationName, Exception e) {
        logFallbackError(operationName, "YTS", e);
        return null;
    }

    private void ytsVoidFallback(Runnable operation, String operationName, Exception e) {
        logFallbackError(operationName, "YTS", e);
    }

    private <T> T tmdbFallback(Supplier<T> operation, String operationName, Exception e) {
        logFallbackError(operationName, "TMDB", e);
        return null;
    }

    private void tmdbVoidFallback(Runnable operation, String operationName, Exception e) {
        logFallbackError(operationName, "TMDB", e);
    }

    /**
     * Log fallback errors with appropriate level based on exception type.
     * Circuit breaker open is logged at WARN level (expected degraded state),
     * while other errors are logged at ERROR level.
     */
    private void logFallbackError(String operationName, String serviceName, Exception e) {
        if (e instanceof CallNotPermittedException) {
            // Circuit breaker is open - this is an expected degraded state, not an error
            log.warn("{} - {} circuit breaker is OPEN, skipping operation", operationName, serviceName);
        } else {
            // Actual error occurred after all retry attempts
            log.error("{} - Operation failed after all resilience patterns", operationName, e);
        }
    }
}