package org.danuja25.cinesurfer.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration properties for TMDB API integration.
 * 
 * TMDB API provides movie and TV show metadata with the following
 * characteristics:
 * - Rate limit: ~40 requests/second (soft limit, respect 429 responses)
 * - Authentication: Bearer token in Authorization header
 */
@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "external.tmdb")
public class TmdbProperties {

    /**
     * TMDB API Read Access Token (Bearer token)
     * Get from: https://www.themoviedb.org/settings/api
     */
    private String apiKey;

    /**
     * TMDB API base URL
     */
    private String baseUrl = "https://api.themoviedb.org/3";

    /**
     * Request timeout in seconds
     */
    private int timeout = 30;

    /**
     * Whether TMDB integration is enabled
     */
    private boolean enabled = true;

    /**
     * Rate limiting: requests per second (conservative limit below TMDB's ~40/s)
     */
    private int requestsPerSecond = 30;

    /**
     * Rate limiting: burst capacity
     */
    private int burstCapacity = 10;
}
