package org.danuja25.cinesurfer.service;

import org.apache.commons.lang3.StringUtils;
import org.danuja25.cinesurfer.crawler.CastPhotoCrawler;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.crawler.PosterCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.danuja25.cinesurfer.dto.TmdbFindResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;
import static java.util.Objects.nonNull;

@Service
public class ImdbFacade {

    private static final Logger LOGGER = LoggerFactory.getLogger(ImdbFacade.class);

    private final ImdbCrawler crawler;
    private final PosterCrawler posterCrawler;
    private final CastPhotoCrawler photoCrawler;
    private final RateLimitRetryService retryService;
    private final TmdbApiService tmdbApiService;
    private final FlixService flixService;

    public ImdbFacade(ImdbCrawler crawler,
            PosterCrawler posterCrawler,
            CastPhotoCrawler photoCrawler,
            RateLimitRetryService retryService,
            TmdbApiService tmdbApiService,
            FlixService flixService) {
        this.crawler = crawler;
        this.posterCrawler = posterCrawler;
        this.photoCrawler = photoCrawler;
        this.retryService = retryService;
        this.tmdbApiService = tmdbApiService;
        this.flixService = flixService;
    }

    /**
     * Fill IMDb data for multiple flixes in a batch
     */
    public void fillFlixData(Collection<Flix> flixes) {
        var unsuccessfulLinks = new ArrayList<String>();
        int successCount = 0;
        int failureCount = 0;

        LOGGER.info("Starting batch enrichment for {} flixes", flixes.size());

        for (Flix flix : flixes) {
            try {
                LOGGER.debug("Retrieving data for {}", flix.getName());
                boolean success = enrichFlixData(flix, unsuccessfulLinks);
                if (success) {
                    successCount++;
                } else {
                    failureCount++;
                }
            } catch (Exception e) {
                LOGGER.error("Failed to enrich flix: {}", flix.getName(), e);
                unsuccessfulLinks.add(flix.getName() + " - Exception: " + e.getMessage());
                failureCount++;
            }
        }

        LOGGER.info("Batch enrichment complete. Success: {}, Failed: {}", successCount, failureCount);

        if (!unsuccessfulLinks.isEmpty()) {
            LOGGER.warn("Failed to enrich {} flixes:", unsuccessfulLinks.size());
            unsuccessfulLinks.forEach(link -> LOGGER.warn("  - {}", link));
        }
    }

    /**
     * Enriches a single flix with IMDb data, using retry logic for rate-limited
     * operations.
     * Returns true if enrichment was successful, false otherwise.
     */
    public boolean enrichFlixData(Flix flix, ArrayList<String> unsuccessfulLinks) {
        if (flix == null) {
            LOGGER.warn("Cannot enrich null flix");
            return false;
        }

        LOGGER.info("Starting enrichment for: {}", flix.getName());

        // Step 1: Find IMDb ID if missing
        if (StringUtils.isBlank(flix.getImdbId())) {
            // Step 1a: Try TMDb title search first (legal, reliable, fuzzy matching)
            if (tmdbApiService.isEnabled() && StringUtils.isNotBlank(flix.getName())) {
                try {
                    Optional<String> tmdbImdbId = tmdbApiService.findImdbIdByTitle(
                            flix.getName(),
                            flix.getYear() > 0 ? flix.getYear() : null);
                    if (tmdbImdbId.isPresent()) {
                        flix.setImdbId(tmdbImdbId.get());
                        LOGGER.info("Found IMDb ID {} via TMDb search for {}", tmdbImdbId.get(), flix.getName());
                    }
                } catch (Exception e) {
                    LOGGER.warn("TMDb search failed for {}: {}", flix.getName(), e.getMessage());
                    // Fall through to IMDb scraping
                }
            }

            // Step 1b: Fall back to IMDb scraping if TMDb didn't find it
            if (StringUtils.isBlank(flix.getImdbId())) {
                try {
                    Optional<String> imdbId = retryService.executeWithImdbRetry(
                            () -> crawler.findImdbId(flix),
                            "Find IMDb ID for " + flix.getName());

                    if (nonNull(imdbId) && imdbId.isPresent()) {
                        flix.setImdbId(imdbId.get());
                        LOGGER.info("Found IMDb ID {} via IMDb scraping for {}", imdbId.get(), flix.getName());
                    } else {
                        String errorMsg = flix.getName() + " - No IMDb ID found";
                        unsuccessfulLinks.add(errorMsg);
                        LOGGER.warn(errorMsg);
                        return false;
                    }
                } catch (Exception e) {
                    String errorMsg = flix.getName() + " - Failed to find IMDb ID: " + e.getMessage();
                    unsuccessfulLinks.add(errorMsg);
                    LOGGER.error("Failed to find IMDb ID for {}", flix.getName(), e);
                    return false;
                }
            }
        }

        // Verify we have IMDb ID before proceeding
        if (StringUtils.isBlank(flix.getImdbId())) {
            String errorMsg = flix.getName() + " - No IMDb ID available";
            unsuccessfulLinks.add(errorMsg);
            LOGGER.warn(errorMsg);
            return false;
        }

        var overallSuccess = true;

        // Step 1.5: Detect media type using TMDB API (if type not already set)
        if (flix.getType() == null && tmdbApiService.isEnabled()) {
            try {
                Optional<TmdbFindResponse> tmdbResponse = tmdbApiService.findByImdbId(flix.getImdbId());
                if (tmdbResponse.isPresent()) {
                    String mediaType = tmdbApiService.determineMediaType(tmdbResponse.get());
                    if (mediaType != null) {
                        FlixType flixType = "TV_SERIES".equals(mediaType) ? FlixType.TV_SERIES : FlixType.MOVIE;
                        flix.setType(flixType);
                        LOGGER.info("Detected media type {} for {} via TMDB", flixType, flix.getName());
                    } else {
                        LOGGER.debug("Could not determine media type for {} from TMDB", flix.getName());
                    }
                } else {
                    LOGGER.debug("No TMDB results for IMDb ID: {}", flix.getImdbId());
                }
            } catch (Exception e) {
                LOGGER.warn("Failed to detect media type via TMDB for {}: {}", flix.getName(), e.getMessage());
                // Don't fail enrichment if TMDB lookup fails - this is a non-critical
                // enhancement
            }
        }

        // Step 2: Fill cast and tags (with retry)
        boolean hasCastInDb = false;
        boolean hasPosterInDb = false;
        
        if (flix.getId() > 0) {
            Optional<Flix> detailedFlix = flixService.getFlix(flix.getId());
            if (detailedFlix.isPresent()) {
                hasCastInDb = detailedFlix.get().getCast() != null && !detailedFlix.get().getCast().isEmpty();
                hasPosterInDb = detailedFlix.get().getPoster() != null;
            }
        }

        if (!hasCastInDb || (flix.getTags() == null || flix.getTags().isEmpty())) {
            LOGGER.debug("Filling cast and tags for: {}", flix.getName());

            try {
                retryService.executeWithImdbRetryVoid(
                        () -> crawler.fillCastAndTags(flix),
                        "Fill cast and tags for " + flix.getName());
                LOGGER.debug("Successfully filled cast ({}) and tags ({}) for {}",
                        flix.getCast() != null ? flix.getCast().size() : 0,
                        flix.getTags() != null ? flix.getTags().size() : 0,
                        flix.getName());
            } catch (Exception e) {
                String errorMsg = flix.getName() + " - Cast/Tags failed: " + e.getMessage();
                unsuccessfulLinks.add(errorMsg);
                LOGGER.error("Failed to fill cast and tags for {}", flix.getName(), e);
                overallSuccess = false;
            }
        } else {
            LOGGER.debug("Skipping cast and tags for {} (already populated)", flix.getName());
        }

        // Step 3: Download poster (with retry)
        if (!hasPosterInDb) {
            LOGGER.debug("Downloading poster for: {}", flix.getName());

            try {
                retryService.executeWithImdbRetryVoid(
                        () -> posterCrawler.downloadPoster(flix),
                        "Download poster for " + flix.getName());

                if (flix.getPoster() != null) {
                    LOGGER.debug("Successfully downloaded poster for {}", flix.getName());
                } else {
                    LOGGER.warn("Poster download returned null for {}", flix.getName());
                }
            } catch (Exception e) {
                String errorMsg = flix.getName() + " - Poster download failed: " + e.getMessage();
                unsuccessfulLinks.add(errorMsg);
                LOGGER.error("Failed to download poster for {}", flix.getName(), e);
                overallSuccess = false;
            }
        } else {
            LOGGER.debug("Skipping poster for {} (already exists)", flix.getName());
        }

        // Step 4: Download cast photos (with retry)
        if (flix.getCast() != null && !flix.getCast().isEmpty()) {
            // Count how many cast members need photos
            long castNeedingPhotos = flix.getCast().stream()
                    .filter(member -> member.photo() == null)
                    .count();

            if (castNeedingPhotos > 0) {
                LOGGER.debug("Downloading photos for {} cast members of {}", castNeedingPhotos, flix.getName());

                try {
                    retryService.executeWithImdbRetryVoid(
                            () -> {
                                var castMembers = photoCrawler.downloadPosters(flix.getCast());
                                flix.setCast(castMembers);
                            },
                            "Download cast photos for " + flix.getName());
                    LOGGER.debug("Successfully downloaded cast photos for {}", flix.getName());
                } catch (Exception e) {
                    String errorMsg = flix.getName() + " - Cast photos failed: " + e.getMessage();
                    unsuccessfulLinks.add(errorMsg);
                    LOGGER.error("Failed to download cast photos for {}", flix.getName(), e);
                    overallSuccess = false;
                }
            } else {
                LOGGER.debug("Skipping cast photos for {} (all cast members have photos)", flix.getName());
            }
        }

        if (overallSuccess) {
            LOGGER.info("Successfully enriched all data for: {}", flix.getName());
        } else {
            LOGGER.warn("Partial enrichment for {}: some operations failed", flix.getName());
        }

        return overallSuccess;
    }

    /**
     * Convenience method for enriching a single flix without tracking unsuccessful
     * links
     */
    public boolean enrichFlixData(Flix flix) {
        ArrayList<String> unsuccessfulLinks = new ArrayList<>();
        return enrichFlixData(flix, unsuccessfulLinks);
    }
}