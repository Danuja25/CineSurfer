package org.danuja25.cinesurfer.config;

import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.retry.backoff.ExponentialBackOffPolicy;
import org.springframework.retry.policy.SimpleRetryPolicy;
import org.springframework.retry.support.RetryTemplate;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableRetry
public class RateLimitRetryConfig {

    @Value("${cinesurfer.processing.retry-attempts:3}")
    private int maxRetryAttempts;

    @Value("${cinesurfer.processing.retry-delay:5000}")
    private long retryDelay;

    /**
     * RetryTemplate for IMDb operations with exponential backoff
     */
    @Bean
    @Primary
    @Qualifier("imdbRetryTemplate")
    public RetryTemplate imdbRetryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();

        // Configure which exceptions should trigger a retry
        Map<Class<? extends Throwable>, Boolean> retryableExceptions = new HashMap<>();
        retryableExceptions.put(RateLimitExceededException.class, true);
        retryableExceptions.put(IOException.class, true);

        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy(maxRetryAttempts, retryableExceptions);
        retryTemplate.setRetryPolicy(retryPolicy);

        // Exponential backoff: starts at retryDelay, multiplies by 2 each time
        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(retryDelay);
        backOffPolicy.setMultiplier(2.0);
        backOffPolicy.setMaxInterval(retryDelay * 10); // Max 10x initial delay
        retryTemplate.setBackOffPolicy(backOffPolicy);

        return retryTemplate;
    }

    /**
     * RetryTemplate for YTS operations with exponential backoff
     */
    @Bean
    @Qualifier("ytsRetryTemplate")
    public RetryTemplate ytsRetryTemplate() {
        RetryTemplate retryTemplate = new RetryTemplate();

        Map<Class<? extends Throwable>, Boolean> retryableExceptions = new HashMap<>();
        retryableExceptions.put(RateLimitExceededException.class, true);
        retryableExceptions.put(IOException.class, true);

        SimpleRetryPolicy retryPolicy = new SimpleRetryPolicy(maxRetryAttempts, retryableExceptions);
        retryTemplate.setRetryPolicy(retryPolicy);

        ExponentialBackOffPolicy backOffPolicy = new ExponentialBackOffPolicy();
        backOffPolicy.setInitialInterval(retryDelay);
        backOffPolicy.setMultiplier(2.0);
        backOffPolicy.setMaxInterval(retryDelay * 10);
        retryTemplate.setBackOffPolicy(backOffPolicy);

        return retryTemplate;
    }
}