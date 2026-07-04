package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dto.NextEpisodeInfo;
import org.danuja25.cinesurfer.dto.TmdbTvDetailsResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;

/**
 * Service that orchestrates TMDB API lookups to fetch next episode information
 * for favourite TV series.
 */
@Service
public class NextEpisodeService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NextEpisodeService.class);

    private final FavouriteService favouriteService;
    private final TmdbService tmdbService;

    public NextEpisodeService(FavouriteService favouriteService, TmdbService tmdbService) {
        this.favouriteService = favouriteService;
        this.tmdbService = tmdbService;
    }

    /**
     * Get next episode air dates for all favourite TV series.
     * <p>
     * For each favourite TV series with an IMDb ID:
     * 1. Resolve IMDb ID → TMDB TV ID via Find API
     * 2. Call TV Details API to get next_episode_to_air
     * 3. Map results to NextEpisodeInfo DTOs
     * <p>
     * Individual failures are logged and skipped (partial results returned).
     * Lookups are parallelized using virtual threads for performance.
     *
     * @return List of NextEpisodeInfo for each resolvable favourite TV show
     */
    public List<NextEpisodeInfo> getNextEpisodesForFavourites() {
        if (!tmdbService.isEnabled()) {
            LOGGER.warn("TMDB integration is not enabled. Cannot fetch next episodes.");
            return List.of();
        }

        List<FavouriteEntity> favouriteTvSeries = favouriteService.getFavouriteTvSeries();
        LOGGER.info("Fetching next episodes for {} favourite TV series", favouriteTvSeries.size());

        if (favouriteTvSeries.isEmpty()) {
            return List.of();
        }

        // Parallelize TMDB lookups using virtual threads
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<CompletableFuture<NextEpisodeInfo>> futures = favouriteTvSeries.stream()
                    .map(fav -> CompletableFuture.supplyAsync(() -> fetchNextEpisodeInfo(fav.getFlix()), executor))
                    .toList();

            List<NextEpisodeInfo> results = futures.stream()
                    .map(future -> {
                        try {
                            return future.join();
                        } catch (Exception e) {
                            LOGGER.error("Error fetching next episode info: {}", e.getMessage());
                            return null;
                        }
                    })
                    .filter(Objects::nonNull)
                    .toList();

            LOGGER.info("Fetched next episode info for {}/{} favourite TV shows",
                    results.size(), favouriteTvSeries.size());
            return results;
        }
    }

    /**
     * Fetch next episode info for a single TV show.
     * Returns null if the show cannot be resolved or TMDB returns no data.
     */
    private NextEpisodeInfo fetchNextEpisodeInfo(FlixEntity flix) {
        String imdbId = flix.getImdbId();
        LOGGER.debug("Looking up next episode for '{}' (IMDb: {})", flix.getName(), imdbId);

        try {
            // Step 1: Resolve IMDb ID → TMDB TV ID
            Optional<Long> tmdbIdOpt = tmdbService.findTmdbTvIdByImdbId(imdbId);
            if (tmdbIdOpt.isEmpty()) {
                LOGGER.debug("Could not resolve TMDB TV ID for '{}' (IMDb: {})", flix.getName(), imdbId);
                return null;
            }

            // Step 2: Get TV Details
            Optional<TmdbTvDetailsResponse> detailsOpt = tmdbService.getTvDetails(tmdbIdOpt.get());
            if (detailsOpt.isEmpty()) {
                LOGGER.debug("No TMDB TV details returned for '{}' (TMDB ID: {})", flix.getName(), tmdbIdOpt.get());
                return null;
            }

            // Step 3: Map to NextEpisodeInfo
            return mapToNextEpisodeInfo(flix, detailsOpt.get());

        } catch (Exception e) {
            LOGGER.error("Failed to fetch next episode for '{}' (IMDb: {}): {}",
                    flix.getName(), imdbId, e.getMessage());
            return null;
        }
    }

    private NextEpisodeInfo mapToNextEpisodeInfo(FlixEntity flix, TmdbTvDetailsResponse details) {
        NextEpisodeInfo.NextEpisodeInfoBuilder builder = NextEpisodeInfo.builder()
                .flixId(flix.getId())
                .showName(flix.getName())
                .imdbId(flix.getImdbId())
                .status(details.getStatus())
                .totalSeasons(details.getNumberOfSeasons())
                .totalEpisodes(details.getNumberOfEpisodes());

        // Map next episode
        TmdbTvDetailsResponse.Episode nextEp = details.getNextEpisodeToAir();
        if (nextEp != null) {
            builder.nextEpisodeName(nextEp.getName())
                    .nextEpisodeAirDate(nextEp.getAirDate())
                    .nextEpisodeSeasonNumber(nextEp.getSeasonNumber())
                    .nextEpisodeNumber(nextEp.getEpisodeNumber())
                    .nextEpisodeType(nextEp.getEpisodeType());
        }

        // Map last episode (useful context when no next episode)
        TmdbTvDetailsResponse.Episode lastEp = details.getLastEpisodeToAir();
        if (lastEp != null) {
            builder.lastEpisodeName(lastEp.getName())
                    .lastEpisodeAirDate(lastEp.getAirDate());
        }

        return builder.build();
    }
}
