package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.retry.RetryCallback;
import org.springframework.retry.support.RetryTemplate;
import org.springframework.stereotype.Service;

import java.util.function.Supplier;

@Service
public class RateLimitRetryService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RateLimitRetryService.class);

    private final RetryTemplate imdbRetryTemplate;
    private final RetryTemplate ytsRetryTemplate;

    public RateLimitRetryService(
            @Qualifier("imdbRetryTemplate") RetryTemplate imdbRetryTemplate,
            @Qualifier("ytsRetryTemplate") RetryTemplate ytsRetryTemplate) {
        this.imdbRetryTemplate = imdbRetryTemplate;
        this.ytsRetryTemplate = ytsRetryTemplate;
    }

    /**
     * Execute an IMDb operation with retry logic
     */
    public <T> T executeWithImdbRetry(Supplier<T> operation, String operationName) {
        return imdbRetryTemplate.execute(context -> {
            if (context.getRetryCount() > 0) {
                LOGGER.info("Retrying {} operation (attempt {})",
                        operationName, context.getRetryCount() + 1);
            }
            try {
                return operation.get();
            } catch (RateLimitExceededException e) {
                LOGGER.warn("{} - Rate limit exceeded, will retry", operationName);
                throw e;
            }
        }, context -> {
            LOGGER.error("{} - All retry attempts exhausted", operationName);
            return null;
        });
    }

    /**
     * Execute an IMDb operation with retry logic (void return)
     */
    public void executeWithImdbRetryVoid(Runnable operation, String operationName) {
        imdbRetryTemplate.execute((RetryCallback<Void, RuntimeException>) context -> {
            if (context.getRetryCount() > 0) {
                LOGGER.info("Retrying {} operation (attempt {})",
                        operationName, context.getRetryCount() + 1);
            }
            try {
                operation.run();
                return null;
            } catch (RateLimitExceededException e) {
                LOGGER.warn("{} - Rate limit exceeded, will retry", operationName);
                throw e;
            }
        }, context -> {
            LOGGER.error("{} - All retry attempts exhausted", operationName);
            return null;
        });
    }

    /**
     * Execute a YTS operation with retry logic
     */
    public <T> T executeWithYtsRetry(Supplier<T> operation, String operationName) {
        return ytsRetryTemplate.execute((RetryCallback<T, RuntimeException>) context -> {
            if (context.getRetryCount() > 0) {
                LOGGER.info("Retrying {} operation (attempt {})",
                        operationName, context.getRetryCount() + 1);
            }
            try {
                return operation.get();
            } catch (RateLimitExceededException e) {
                LOGGER.warn("{} - Rate limit exceeded, will retry", operationName);
                throw e;
            }
        }, context -> {
            LOGGER.error("{} - All retry attempts exhausted", operationName);
            return null;
        });
    }

    /**
     * Execute a YTS operation with retry logic (void return)
     */
    public void executeWithYtsRetryVoid(Runnable operation, String operationName) {
        ytsRetryTemplate.execute((RetryCallback<Void, RuntimeException>) context -> {
            if (context.getRetryCount() > 0) {
                LOGGER.info("Retrying {} operation (attempt {})",
                        operationName, context.getRetryCount() + 1);
            }
            try {
                operation.run();
                return null;
            } catch (RateLimitExceededException e) {
                LOGGER.warn("{} - Rate limit exceeded, will retry", operationName);
                throw e;
            }
        }, context -> {
            LOGGER.error("{} - All retry attempts exhausted", operationName);
            return null;
        });
    }
}