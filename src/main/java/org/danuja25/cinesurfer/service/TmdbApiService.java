package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.config.TmdbProperties;
import org.danuja25.cinesurfer.dto.TmdbExternalIdsResponse;
import org.danuja25.cinesurfer.dto.TmdbFindResponse;
import org.danuja25.cinesurfer.dto.TmdbSearchResponse;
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
 * Service for interacting with the TMDB API.
 *
 * Supports:
 * - Find By ID: search using external identifiers (like IMDb IDs)
 * - Search: find movies/TV shows by title and year
 * - External IDs: retrieve IMDb ID from a TMDb ID
 *
 * @see <a href="https://developer.themoviedb.org/reference/find-by-id">TMDB Find API</a>
 * @see <a href="https://developer.themoviedb.org/reference/search-movie">TMDB Search Movie API</a>
 */
@Service
public class TmdbApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TmdbApiService.class);
    private static final String FIND_ENDPOINT = "/find/{externalId}";
    private static final String SEARCH_MOVIE_ENDPOINT = "/search/movie";
    private static final String SEARCH_TV_ENDPOINT = "/search/tv";
    private static final String MOVIE_EXTERNAL_IDS_ENDPOINT = "/movie/{tmdbId}/external_ids";
    private static final String TV_EXTERNAL_IDS_ENDPOINT = "/tv/{tmdbId}/external_ids";
    private static final String IMDB_EXTERNAL_SOURCE = "imdb_id";
    private static final String TMDB_HOST = "api.themoviedb.org";

    private final WebClient webClient;
    private final TmdbProperties tmdbProperties;
    private final RateLimitingService rateLimitingService;

    public TmdbApiService(WebClient.Builder webClientBuilder,
            TmdbProperties tmdbProperties,
            RateLimitingService rateLimitingService) {
        this.tmdbProperties = tmdbProperties;
        this.rateLimitingService = rateLimitingService;
        this.webClient = webClientBuilder
                .baseUrl(tmdbProperties.getBaseUrl())
                .defaultHeader("Authorization", "Bearer " + tmdbProperties.getApiKey())
                .defaultHeader("Accept", "application/json")
                .build();
    }

    /**
     * Find content by IMDb ID using the TMDB Find API.
     *
     * @param imdbId The IMDb ID (e.g., "tt1234567")
     * @return Optional containing the find response, or empty if not found or error occurred
     */
    public Optional<TmdbFindResponse> findByImdbId(String imdbId) {
        if (!tmdbProperties.isEnabled()) {
            LOGGER.debug("TMDB integration is disabled, skipping lookup for {}", imdbId);
            return Optional.empty();
        }

        if (imdbId == null || imdbId.isBlank()) {
            LOGGER.warn("Cannot search TMDB with null or blank IMDb ID");
            return Optional.empty();
        }

        String normalizedId = normalizeImdbId(imdbId);

        if (!rateLimitingService.tryConsumeWithWait(TMDB_HOST, Duration.ofSeconds(tmdbProperties.getTimeout()))) {
            LOGGER.warn("Rate limit exceeded for TMDB API, skipping request for {}", normalizedId);
            throw new RateLimitExceededException("TMDB API rate limit exceeded");
        }

        LOGGER.debug("Searching TMDB for IMDb ID: {}", normalizedId);

        try {
            TmdbFindResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path(FIND_ENDPOINT)
                            .queryParam("external_source", IMDB_EXTERNAL_SOURCE)
                            .build(normalizedId))
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            LOGGER.warn("TMDB rate limit exceeded (429)");
                            return Mono.error(new RateLimitExceededException("TMDB API rate limit exceeded (429)"));
                        }
                        return clientResponse.createException();
                    })
                    .bodyToMono(TmdbFindResponse.class)
                    .timeout(Duration.ofSeconds(tmdbProperties.getTimeout()))
                    .block();

            if (response != null) {
                LOGGER.debug("TMDB response for {}: movies={}, tv={}",
                        normalizedId,
                        response.hasMovieResults() ? response.getMovieResults().size() : 0,
                        response.hasTvResults() ? response.getTvResults().size() : 0);
                return Optional.of(response);
            }

            LOGGER.debug("No TMDB response for IMDb ID: {}", normalizedId);
            return Optional.empty();

        } catch (RateLimitExceededException e) {
            throw e;
        } catch (WebClientResponseException.NotFound e) {
            LOGGER.debug("No TMDB results found for IMDb ID: {}", normalizedId);
            return Optional.empty();
        } catch (Exception e) {
            LOGGER.error("Error fetching from TMDB for IMDb ID {}: {}", normalizedId, e.getMessage());
            return Optional.empty();
        }
    }

    // ──────────────────────────────────────────────────────────────
    // Search by Title + Year
    // ──────────────────────────────────────────────────────────────

    /**
     * Search for movies by title and optional year using TMDB Search API.
     *
     * @param title the movie title to search for
     * @param year  optional release year to narrow results (can be null)
     * @return Optional containing search results, or empty if not found
     */
    public Optional<TmdbSearchResponse> searchMovie(String title, Integer year) {
        return performSearch(SEARCH_MOVIE_ENDPOINT, title, year, "year");
    }

    /**
     * Search for TV shows by title and optional year using TMDB Search API.
     *
     * @param title the TV show name to search for
     * @param year  optional first air date year to narrow results (can be null)
     * @return Optional containing search results, or empty if not found
     */
    public Optional<TmdbSearchResponse> searchTv(String title, Integer year) {
        return performSearch(SEARCH_TV_ENDPOINT, title, year, "first_air_date_year");
    }

    /**
     * Get external IDs (including IMDb ID) for a movie by its TMDb ID.
     *
     * @param tmdbId the TMDb movie ID
     * @return Optional containing the external IDs response
     */
    public Optional<TmdbExternalIdsResponse> getMovieExternalIds(long tmdbId) {
        return fetchExternalIds(MOVIE_EXTERNAL_IDS_ENDPOINT, tmdbId);
    }

    /**
     * Get external IDs (including IMDb ID) for a TV show by its TMDb ID.
     *
     * @param tmdbId the TMDb TV show ID
     * @return Optional containing the external IDs response
     */
    public Optional<TmdbExternalIdsResponse> getTvExternalIds(long tmdbId) {
        return fetchExternalIds(TV_EXTERNAL_IDS_ENDPOINT, tmdbId);
    }

    /**
     * High-level convenience method: search TMDb by title+year and return the IMDb ID
     * of the best match, if found.
     * <p>
     * Tries movie search first. If no results, tries TV search.
     *
     * @param title the title to search for
     * @param year  optional year (can be null)
     * @return Optional containing the IMDb ID, or empty if not found
     */
    public Optional<String> findImdbIdByTitle(String title, Integer year) {
        if (!isEnabled()) {
            return Optional.empty();
        }

        if (title == null || title.isBlank()) {
            return Optional.empty();
        }

        LOGGER.info("Searching TMDb for '{}' ({})", title, year);

        // Try movie search first
        Optional<TmdbSearchResponse> movieResponse = searchMovie(title, year);
        if (movieResponse.isPresent() && movieResponse.get().hasResults()) {
            TmdbSearchResponse.SearchResult topResult = movieResponse.get().getResults().get(0);
            LOGGER.debug("TMDb movie match: '{}' ({})", topResult.getDisplayTitle(), topResult.getYear());

            Optional<TmdbExternalIdsResponse> extIds = getMovieExternalIds(topResult.getId());
            if (extIds.isPresent() && extIds.get().hasImdbId()) {
                LOGGER.info("Found IMDb ID {} via TMDb movie search for '{}'",
                        extIds.get().getImdbId(), title);
                return Optional.of(extIds.get().getImdbId());
            }
        }

        // Fall back to TV search
        Optional<TmdbSearchResponse> tvResponse = searchTv(title, year);
        if (tvResponse.isPresent() && tvResponse.get().hasResults()) {
            TmdbSearchResponse.SearchResult topResult = tvResponse.get().getResults().get(0);
            LOGGER.debug("TMDb TV match: '{}' ({})", topResult.getDisplayTitle(), topResult.getYear());

            Optional<TmdbExternalIdsResponse> extIds = getTvExternalIds(topResult.getId());
            if (extIds.isPresent() && extIds.get().hasImdbId()) {
                LOGGER.info("Found IMDb ID {} via TMDb TV search for '{}'",
                        extIds.get().getImdbId(), title);
                return Optional.of(extIds.get().getImdbId());
            }
        }

        LOGGER.debug("No TMDb results found for '{}' ({})", title, year);
        return Optional.empty();
    }

    /**
     * Determine the media type based on TMDB Find response.
     */
    public String determineMediaType(TmdbFindResponse response) {
        if (response == null) {
            return null;
        }

        boolean hasMovies = response.hasMovieResults();
        boolean hasTv = response.hasTvResults();

        if (hasMovies && !hasTv) {
            return "MOVIE";
        } else if (hasTv && !hasMovies) {
            return "TV_SERIES";
        } else if (hasMovies && hasTv) {
            LOGGER.warn("Ambiguous TMDB result: both movie and TV results found");
            return "MOVIE";
        }

        return null;
    }

    /**
     * Check if TMDB integration is enabled
     */
    public boolean isEnabled() {
        return tmdbProperties.isEnabled() &&
                tmdbProperties.getApiKey() != null &&
                !tmdbProperties.getApiKey().isBlank();
    }

    // ──────────────────────────────────────────────────────────────
    // Internal helpers
    // ──────────────────────────────────────────────────────────────

    private Optional<TmdbSearchResponse> performSearch(String endpoint, String title,
            Integer year, String yearParamName) {
        if (!tmdbProperties.isEnabled()) {
            return Optional.empty();
        }

        if (title == null || title.isBlank()) {
            return Optional.empty();
        }

        if (!rateLimitingService.tryConsumeWithWait(TMDB_HOST, Duration.ofSeconds(tmdbProperties.getTimeout()))) {
            throw new RateLimitExceededException("TMDB API rate limit exceeded");
        }

        try {
            TmdbSearchResponse response = webClient.get()
                    .uri(uriBuilder -> {
                        uriBuilder.path(endpoint).queryParam("query", title);
                        if (year != null && year != 0) {
                            uriBuilder.queryParam(yearParamName, year);
                        }
                        return uriBuilder.build();
                    })
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            return Mono.error(new RateLimitExceededException("TMDB rate limit exceeded (429)"));
                        }
                        return clientResponse.createException();
                    })
                    .bodyToMono(TmdbSearchResponse.class)
                    .timeout(Duration.ofSeconds(tmdbProperties.getTimeout()))
                    .block();

            if (response != null && response.hasResults()) {
                LOGGER.debug("TMDb search for '{}' ({}): {} results found",
                        title, year, response.getTotalResults());
                return Optional.of(response);
            }

            return Optional.empty();

        } catch (RateLimitExceededException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.error("TMDb search failed for '{}': {}", title, e.getMessage());
            return Optional.empty();
        }
    }

    private Optional<TmdbExternalIdsResponse> fetchExternalIds(String endpoint, long tmdbId) {
        if (!tmdbProperties.isEnabled()) {
            return Optional.empty();
        }

        if (!rateLimitingService.tryConsumeWithWait(TMDB_HOST, Duration.ofSeconds(tmdbProperties.getTimeout()))) {
            throw new RateLimitExceededException("TMDB API rate limit exceeded");
        }

        try {
            TmdbExternalIdsResponse response = webClient.get()
                    .uri(uriBuilder -> uriBuilder.path(endpoint).build(tmdbId))
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, clientResponse -> {
                        if (clientResponse.statusCode().value() == 429) {
                            return Mono.error(new RateLimitExceededException("TMDB rate limit exceeded (429)"));
                        }
                        return clientResponse.createException();
                    })
                    .bodyToMono(TmdbExternalIdsResponse.class)
                    .timeout(Duration.ofSeconds(tmdbProperties.getTimeout()))
                    .block();

            return Optional.ofNullable(response);

        } catch (RateLimitExceededException e) {
            throw e;
        } catch (Exception e) {
            LOGGER.error("Failed to fetch external IDs for TMDb ID {}: {}", tmdbId, e.getMessage());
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
