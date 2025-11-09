package org.danuja25.cinesurfer.service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.BandwidthBuilder;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixMetadata;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

/**
 * Service to enrich flixes without IMDb IDs using Groq API.
 * Handles batch processing with rate limiting.
 */
@Service
public class GroqEnrichmentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroqEnrichmentService.class);

    private final GroqApiService groqApiService;
    private final FlixHandler flixHandler;
    private final Bucket rateLimitBucket;
    private final int batchSize;
    private final boolean enabled;

    public GroqEnrichmentService(
            GroqApiService groqApiService,
            FlixHandler flixHandler,
            @Value("${cinesurfer.groq.requests-per-minute:20}") int requestsPerMinute,
            @Value("${cinesurfer.groq.batch-size:50}") int batchSize,
            @Value("${cinesurfer.groq.enabled:true}") boolean enabled) {
        this.groqApiService = groqApiService;
        this.flixHandler = flixHandler;
        this.batchSize = batchSize;
        this.enabled = enabled;

        var limit = Bandwidth.builder().capacity(requestsPerMinute).refillIntervally(requestsPerMinute, Duration.ofMinutes(1)).build();
        this.rateLimitBucket = Bucket.builder().addLimit(limit).build();

        LOGGER.info("Groq enrichment service initialized with {} requests/minute, batch size: {}",
                requestsPerMinute, batchSize);
    }

    @Async
    public CompletableFuture<EnrichmentResult> deriveDetailsOfFlixesWithoutImdbId(final List<Flix> newFlixes) {

        if (!enabled) {
            LOGGER.info("Groq enrichment is disabled");
            return CompletableFuture.completedFuture(
                    new EnrichmentResult(0, 0, 0, "Groq enrichment is disabled")
            );
        }

        if (newFlixes == null || newFlixes.isEmpty()) {
            LOGGER.info("No flixes provided for enrichment");
            return CompletableFuture.completedFuture(
                    new EnrichmentResult(0, 0, 0, "No flixes to process")
            );
        }

        LOGGER.info("Found {} flixes without IMDb ID to process", newFlixes.size());

        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        AtomicInteger skippedCount = new AtomicInteger(0);
        List<Flix> updatedFlixes = new ArrayList<>();

        // Process in batches
        int totalBatches = (int) Math.ceil((double) newFlixes.size() / batchSize);

        for (int i = 0; i < newFlixes.size(); i += batchSize) {
            int batchNum = (i / batchSize) + 1;
            int end = Math.min(i + batchSize, newFlixes.size());
            List<Flix> batch = newFlixes.subList(i, end);

            LOGGER.info("Processing batch {}/{} ({} flixes)", batchNum, totalBatches, batch.size());

            for (Flix flix : batch) {
                if (isNull(flix.getId()) || (flix.getId() < 1) || nonNull(flix.getImdbId())) {
                    continue;
                }
                try {
                    // Wait for rate limit token
                    rateLimitBucket.asBlocking().consume(1);

                    // Extract metadata using Groq
                    FlixMetadata metadata =
                            groqApiService.extractMetadataFromPath(flix.getPath());

                    if (metadata != null && metadata.name() != null && metadata.year() != null) {
                        flix.setName(metadata.name());
                        flix.setYear(metadata.year());
                        updatedFlixes.add(flix);
                        successCount.incrementAndGet();

                        LOGGER.debug("Successfully extracted metadata for flix ID {}: {} ({})",
                                flix.getId(), metadata.name(), metadata.year());
                    } else {
                        LOGGER.warn("Could not extract metadata for flix ID {}: {}",
                                flix.getId(), flix.getPath());
                        skippedCount.incrementAndGet();
                    }

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    LOGGER.error("Enrichment interrupted", e);
                    break;
                } catch (Exception e) {
                    LOGGER.error("Failed to process flix ID {}: {}", flix.getId(), flix.getPath(), e);
                    failureCount.incrementAndGet();
                }
            }

            // Save batch progress
            if (!updatedFlixes.isEmpty()) {
                LOGGER.info("Saving batch {}/{} with {} updated flixes",
                        batchNum, totalBatches, updatedFlixes.size());
                flixHandler.saveAll(new ArrayList<>(updatedFlixes));
                updatedFlixes.clear();
            }

            // Add delay between batches to avoid overwhelming the API
            if (batchNum < totalBatches) {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }

        String message = String.format(
                "Groq enrichment complete. Success: %d, Failed: %d, Skipped: %d",
                successCount.get(), failureCount.get(), skippedCount.get()
        );

        LOGGER.info(message);

        return CompletableFuture.completedFuture(
                new EnrichmentResult(
                        successCount.get(),
                        failureCount.get(),
                        skippedCount.get(),
                        message
                )
        );
    }

    public boolean deriveDetailsOfSingleFlix(Flix flix) {
        if (flix == null || flix.getPath() == null || flix.getPath().isBlank()) {
            return false;
        }

        try {
            // Wait for rate limit token
            rateLimitBucket.asBlocking().consume(1);

            FlixMetadata metadata =
                    groqApiService.extractMetadataFromPath(flix.getPath());

            if (metadata != null && metadata.name() != null && metadata.year() != null) {
                flix.setName(metadata.name());
                flix.setYear(metadata.year());
                flixHandler.saveAll(List.of(flix));

                LOGGER.info("Successfully enriched flix ID {}: {} ({})",
                        flix.getId(), metadata.name(), metadata.year());
                return true;
            }

            return false;

        } catch (Exception e) {
            LOGGER.error("Failed to enrich flix ID {}", flix.getId(), e);
            return false;
        }
    }

    public static class EnrichmentResult {
        private final int successCount;
        private final int failureCount;
        private final int skippedCount;
        private final String message;

        public EnrichmentResult(int successCount, int failureCount, int skippedCount, String message) {
            this.successCount = successCount;
            this.failureCount = failureCount;
            this.skippedCount = skippedCount;
            this.message = message;
        }

        public int getSuccessCount() {
            return successCount;
        }

        public int getFailureCount() {
            return failureCount;
        }

        public int getSkippedCount() {
            return skippedCount;
        }

        public String getMessage() {
            return message;
        }

        @Override
        public String toString() {
            return message;
        }
    }
}