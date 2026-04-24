package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.config.TmdbProperties;
import org.danuja25.cinesurfer.dto.TmdbFindResponse;
import org.danuja25.cinesurfer.dto.TmdbTvDetailsResponse;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Optional;

/**
 * Service for interacting with the TMDB API in the CineSurfer (movie-library) project.
 * Provides TV Details lookups and IMDb ID → TMDB ID resolution.
 *
 * @see <a href="https://developer.themoviedb.org/reference/tv-series-details">TMDB TV Details</a>
 * @see <a href="https://developer.themoviedb.org/reference/find-by-id">TMDB Find</a>
 */
@Service
public class TmdbService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TmdbService.class);
    private static final String FIND_ENDPOINT = "/find/{externalId}";
    private static final String TV_DETAILS_ENDPOINT = "/tv/{seriesId}";
    private static final String IMDB_EXTERNAL_SOURCE = "imdb_id";

    private final WebClient webClient;
    private final TmdbProperties tmdbProperties;
    private final RateLimitRetryService rateLimitRetryService;

    public TmdbService(WebClient.Builder webClientBuilder,
            TmdbProperties tmdbProperties,
            RateLimitRetryService rateLimitRetryService) {
        this.tmdbProperties = tmdbProperties;
        this.rateLimitRetryService = rateLimitRetryService;
        this.webClient = webClientBuilder
                .baseUrl(tmdbProperties.getBaseUrl())
                .defaultHeader("Authorization", "Bearer " + tmdbProperties.getApiKey())
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /**
     * Get TV series details including next_episode_to_air and last_episode_to_air.
     *
     * @param tmdbId the TMDB TV series ID
     * @return Optional containing the TV details response
     */
    public Optional<TmdbTvDetailsResponse> getTvDetails(long tmdbId) {
        if (!isEnabled()) {
            LOGGER.debug("TMDB integration is disabled, skipping TV details for TMDB ID {}", tmdbId);
            return Optional.empty();
        }

        return rateLimitRetryService.executeWithTmdbRetry(
                () -> fetchTvDetails(tmdbId),
                "getTvDetails(" + tmdbId + ")");
    }

    /**
     * Resolve an IMDb ID to a TMDB TV series ID using the Find API.
     *
     * @param imdbId The IMDb ID (e.g., "tt1234567")
     * @return Optional containing the TMDB TV series ID, or empty if not found
     */
    public Optional<Long> findTmdbTvIdByImdbId(String imdbId) {
        if (!isEnabled()) {
            return Optional.empty();
        }

        if (imdbId == null || imdbId.isBlank()) {
            return Optional.empty();
        }

        String normalizedId = normalizeImdbId(imdbId);

        Optional<TmdbFindResponse> response = rateLimitRetryService.executeWithTmdbRetry(
                () -> fetchFindByImdbId(normalizedId),
                "findTmdbTvIdByImdbId(" + normalizedId + ")");

        if (response.isPresent() && response.get().hasTvResults()) {
            Long tmdbTvId = response.get().getTvResults().get(0).getId();
            LOGGER.debug("Resolved IMDb ID {} to TMDB TV ID {}", normalizedId, tmdbTvId);
            return Optional.ofNullable(tmdbTvId);
        }

        LOGGER.debug("No TMDB TV result found for IMDb ID: {}", normalizedId);
        return Optional.empty();
    }

    /**
     * Check if TMDB integration is enabled and configured.
     */
    public boolean isEnabled() {
        return tmdbProperties.isEnabled()
                && tmdbProperties.getApiKey() != null
                && !tmdbProperties.getApiKey().isBlank();
    }

    // ──────────────────────────────────────────────────────────────
    // Internal API call methods
    // ──────────────────────────────────────────────────────────────

    private Optional<TmdbTvDetailsResponse> fetchTvDetails(long tmdbId) {
        try {
            TmdbTvDetailsResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(TV_DETAILS_ENDPOINT)
                            .build(tmdbId))
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            return Mono.error(new RateLimitExceededException("TMDB rate limit exceeded (429)"));
                        }
                        return clientResponse.createException();
                    })
                    .bodyToMono(TmdbTvDetailsResponse.class)
                    .timeout(Duration.ofSeconds(tmdbProperties.getTimeout()))
                    .block();

            return Optional.ofNullable(response);

        } catch (RateLimitExceededException e) {
            throw e;
        } catch (WebClientResponseException.NotFound e) {
            LOGGER.debug("No TMDB TV details found for TMDB ID: {}", tmdbId);
            return Optional.empty();
        } catch (Exception e) {
            LOGGER.error("Error fetching TV details for TMDB ID {}: {}", tmdbId, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<TmdbFindResponse> fetchFindByImdbId(String imdbId) {
        try {
            TmdbFindResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(FIND_ENDPOINT)
                            .queryParam("external_source", IMDB_EXTERNAL_SOURCE)
                            .build(imdbId))
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            return Mono.error(new RateLimitExceededException("TMDB rate limit exceeded (429)"));
                        }
                        return clientResponse.createException();
                    })
                    .bodyToMono(TmdbFindResponse.class)
                    .timeout(Duration.ofSeconds(tmdbProperties.getTimeout()))
                    .block();

            return Optional.ofNullable(response);

        } catch (RateLimitExceededException e) {
            throw e;
        } catch (WebClientResponseException.NotFound e) {
            LOGGER.debug("No TMDB results found for IMDb ID: {}", imdbId);
            return Optional.empty();
        } catch (Exception e) {
            LOGGER.error("Error fetching from TMDB for IMDb ID {}: {}", imdbId, e.getMessage());
            return Optional.empty();
        }
    }

    private String normalizeImdbId(String imdbId) {
        if (imdbId.startsWith("tt")) {
            return imdbId;
        }
        if (imdbId.matches("\\d+")) {
            return "tt" + imdbId;
        }
        return imdbId;
    }
}
