package org.danuja25.cinesurfer.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

import org.danuja25.cinesurfer.dataaccess.model.SurferProps;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.MappingProgressEvent;
import org.danuja25.cinesurfer.datatransfer.MappingResult;
import org.danuja25.cinesurfer.datatransfer.ProcessingResult;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.danuja25.cinesurfer.handler.RelevancyHandler;
import org.danuja25.cinesurfer.metrics.FlixMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class MapperService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MapperService.class);
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final FileService fileService;
    private final FlixService flixService;
    private final FlixHandler flixHandler;
    private final RelevancyHandler relevancyHandler;
    private final DataProcessingService dataProcessingService;
    private final FileSystemService fileSystemService;
    private final SurferProps props;
    private final FlixMetrics flixMetrics;
    private final ReentrantLock mappingLock = new ReentrantLock(true);
    private final AtomicBoolean cancelRequested = new AtomicBoolean(false);
    private final int batchSize;
    private final GroqEnrichmentService groqEnrichmentService;
    private final boolean groqEnabled;

    public MapperService(FileService fileService,
                         FlixService flixService,
                         FlixHandler flixHandler,
                         RelevancyHandler relevancyHandler,
                         DataProcessingService dataProcessingService,
                         FileSystemService fileSystemService,
                         SurferProps props,
                         FlixMetrics flixMetrics,
                         GroqEnrichmentService groqEnrichmentService,
                         @Value("${cinesurfer.file-scanning.batch-size:100}") int batchSize,
                         @Value("${cinesurfer.groq.enabled:true}") boolean groqEnabled) {
        this.fileService = fileService;
        this.flixService = flixService;
        this.flixHandler = flixHandler;
        this.relevancyHandler = relevancyHandler;
        this.dataProcessingService = dataProcessingService;
        this.fileSystemService = fileSystemService;
        this.props = props;
        this.flixMetrics = flixMetrics;
        this.groqEnrichmentService = groqEnrichmentService;
        this.batchSize = batchSize;
        this.groqEnabled = groqEnabled;
    }

    public void map() {
        var result = performMapping().join();
        LOGGER.info(result.message());
    }

    public boolean isMappingInProgress() {
        return mappingLock.isLocked();
    }

    public boolean cancelMapping() {
        if (mappingLock.isLocked()) {
            cancelRequested.set(true);
            LOGGER.info("Mapping cancellation requested");
            return true;
        }
        return false;
    }

    @Async
    public CompletableFuture<MappingResult> performMappingWithProgress(Consumer<MappingProgressEvent> progressCallback) {
        if (!mappingLock.tryLock()) {
            LOGGER.warn("Mapping already in progress, skipping");
            progressCallback.accept(createProgressEvent(
                    "FAILED",
                    "ERROR",
                    "Mapping already in progress",
                    0, 0, 0, 0, 0
            ));
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping already in progress", 0)
            );
        }

        LocalDateTime startTime = LocalDateTime.now();
        cancelRequested.set(false);
        flixMetrics.incrementActiveJobs();
        int totalProcessed = 0;
        int successCount = 0;
        int failureCount = 0;
        int skippedCount = 0;

        try {
            // Phase 1: File System Scan
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "SCANNING",
                    "Scanning file system...",
                    0, 0, 0, 0, 0
            ));

            LOGGER.info("Starting file system scan...");
            CompletableFuture<List<Flix>> diskScan = fileSystemService.scanFileSystem();
            List<Flix> diskFlixes = diskScan.get();

            if (checkCancellation(progressCallback)) {
                return CompletableFuture.completedFuture(new MappingResult("Cancelled", 0));
            }

            LOGGER.info("File system scan complete. Found {} flixes on disk", diskFlixes.size());
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "SCANNING",
                    String.format("Found %d flixes on disk", diskFlixes.size()),
                    diskFlixes.size(), 0, 0, 0, 0
            ));

            // Phase 2: Load Repository Data
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "IDENTIFYING",
                    "Loading existing flixes from database...",
                    diskFlixes.size(), 0, 0, 0, 0
            ));

            LOGGER.info("Loading existing flixes from repository...");
            List<Flix> repositoryFlixes = new ArrayList<>(
                    flixHandler.getAllFlixesWithoutPosterAndCast()
            );
            LOGGER.info("Loaded {} flixes from repository", repositoryFlixes.size());

            if (checkCancellation(progressCallback)) {
                return CompletableFuture.completedFuture(new MappingResult("Cancelled", 0));
            }

            // Phase 3: Identify New Flixes
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "IDENTIFYING",
                    "Identifying new flixes...",
                    diskFlixes.size(), 0, 0, 0, 0
            ));

            LOGGER.info("Identifying new flixes...");
            List<Flix> newFlixes = identifyNewFlixes(diskFlixes, repositoryFlixes);

            if (groqEnabled) {
                LOGGER.info("Step 2: Starting Groq enrichment for flixes without IMDb ID...");
                GroqEnrichmentService.EnrichmentResult groqResult =
                        groqEnrichmentService.deriveDetailsOfFlixesWithoutImdbId(newFlixes).get();
            } else {
                LOGGER.info("Groq enrichment disabled, skipping to IMDb mapping");
            }

            diskFlixes.clear();
            diskFlixes = null;
            System.gc();

            if (newFlixes.isEmpty()) {
                LOGGER.info("No new flixes found");
                LocalDateTime endTime = LocalDateTime.now();
                progressCallback.accept(createCompletedEvent(
                        startTime, endTime, 0, 0, 0, 0
                ));
                return CompletableFuture.completedFuture(
                        new MappingResult("No new flixes found", 0)
                );
            }

            if (checkCancellation(progressCallback)) {
                return CompletableFuture.completedFuture(new MappingResult("Cancelled", 0));
            }

            LOGGER.info("Found {} new flixes to process", newFlixes.size());
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "GROQ_ENRICHMENT",
                    String.format("Found %d new flixes. Starting enrichment...", newFlixes.size()),
                    newFlixes.size(), 0, 0, 0, 0
            ));

            // Phase 4: Groq Enrichment
            if (groqEnabled) {
                progressCallback.accept(createProgressEvent(
                        "IN_PROGRESS",
                        "GROQ_ENRICHMENT",
                        "Enriching flixes with Groq AI...",
                        newFlixes.size(), 0, 0, 0, 0
                ));

                LOGGER.info("Starting Groq enrichment for flixes without IMDb ID...");
                GroqEnrichmentService.EnrichmentResult groqResult =
                        groqEnrichmentService.deriveDetailsOfFlixesWithoutImdbId(newFlixes).get();

                successCount += groqResult.getSuccessCount();
                failureCount += groqResult.getFailureCount();
                skippedCount += groqResult.getSkippedCount();

                progressCallback.accept(createProgressEvent(
                        "IN_PROGRESS",
                        "GROQ_ENRICHMENT",
                        String.format("Groq enrichment complete: %d success, %d failed, %d skipped",
                                groqResult.getSuccessCount(), groqResult.getFailureCount(), groqResult.getSkippedCount()),
                        newFlixes.size(), groqResult.getSuccessCount(), successCount, failureCount, skippedCount
                ));
            }

            if (checkCancellation(progressCallback)) {
                return CompletableFuture.completedFuture(new MappingResult("Cancelled", totalProcessed));
            }

            // Phase 5: IMDb Enrichment & Processing
            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "IMDB_ENRICHMENT",
                    "Processing batches and enriching with IMDb data...",
                    newFlixes.size(), 0, successCount, failureCount, skippedCount
            ));

            List<CompletableFuture<ProcessingResult>> batchFutures = processBatchesWithProgress(
                    newFlixes,
                    repositoryFlixes,
                    progressCallback
            );

            for (CompletableFuture<ProcessingResult> future : batchFutures) {
                if (checkCancellation(progressCallback)) {
                    return CompletableFuture.completedFuture(new MappingResult("Cancelled", totalProcessed));
                }

                try {
                    ProcessingResult result = future.get();
                    if (result.success()) {
                        totalProcessed += result.processedCount();
                        successCount += result.processedCount();
                    } else {
                        LOGGER.warn("Batch processing failed: {}", result.errorMessage());
                        failureCount += result.processedCount();
                    }
                } catch (Exception e) {
                    LOGGER.error("Error waiting for batch completion", e);
                    failureCount++;
                }
            }

            LocalDateTime endTime = LocalDateTime.now();
            LOGGER.info("Mapping complete. Processed {} flixes", totalProcessed);

            // Send completion event
            progressCallback.accept(createCompletedEvent(
                    startTime, endTime, totalProcessed, successCount, failureCount, skippedCount
            ));

            return CompletableFuture.completedFuture(
                    new MappingResult("Successfully processed", totalProcessed)
            );

        } catch (OutOfMemoryError e) {
            LOGGER.error("Out of memory during mapping. Processed {} flixes before failure", totalProcessed);
            progressCallback.accept(createProgressEvent(
                    "FAILED",
                    "ERROR",
                    "Out of memory after processing " + totalProcessed + " flixes",
                    0, totalProcessed, successCount, failureCount, skippedCount
            ));
            return CompletableFuture.completedFuture(
                    new MappingResult("Out of memory after processing " + totalProcessed + " flixes", totalProcessed)
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Mapping interrupted. Processed {} flixes", totalProcessed);
            progressCallback.accept(createProgressEvent(
                    "CANCELLED",
                    "CANCELLED",
                    "Mapping interrupted",
                    0, totalProcessed, successCount, failureCount, skippedCount
            ));
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping interrupted", totalProcessed)
            );
        } catch (Exception e) {
            LOGGER.error("Mapping failed after processing {} flixes", totalProcessed, e);
            progressCallback.accept(createProgressEvent(
                    "FAILED",
                    "ERROR",
                    "Mapping failed: " + e.getMessage(),
                    0, totalProcessed, successCount, failureCount, skippedCount
            ));
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping failed: " + e.getMessage(), totalProcessed)
            );
        } finally {
            flixMetrics.decrementActiveJobs();
            cancelRequested.set(false);
            mappingLock.unlock();
            System.gc();
        }
    }

    @Async
    public CompletableFuture<MappingResult> performMapping() {
        return performMappingWithProgress(event -> {
            // No-op callback for backward compatibility
            LOGGER.debug("Progress: {} - {}", event.getPhase(), event.getMessage());
        });
    }

    public void mapImdbIds() {
        flixService.populateImdbIds();
    }

    public void mapCastAndTags() {
        flixService.populateCastAndTags();
    }

    public void calculateRelevancies() {
        relevancyHandler.calculateRelevancies();
    }

    private boolean checkCancellation(Consumer<MappingProgressEvent> progressCallback) {
        if (cancelRequested.get()) {
            LOGGER.info("Mapping cancelled by user");
            progressCallback.accept(createProgressEvent(
                    "CANCELLED",
                    "CANCELLED",
                    "Mapping cancelled by user",
                    0, 0, 0, 0, 0
            ));
            return true;
        }
        return false;
    }

    private List<Flix> identifyNewFlixes(List<Flix> diskFlixes, List<Flix> repositoryFlixes) {
        boolean includeIncomplete = props.isIncludeIncompleteRecords();
        LOGGER.info("Refreshing from disk (includeIncomplete: {})", includeIncomplete);

        List<Flix> newFlixes = fileService.refreshFromDisk(
                flixHandler,
                diskFlixes,
                repositoryFlixes,
                includeIncomplete
        );

        LOGGER.info("Identified {} new flixes", newFlixes.size());
        return newFlixes;
    }

    private List<CompletableFuture<ProcessingResult>> processBatchesWithProgress(
            List<Flix> newFlixes,
            List<Flix> repositoryFlixes,
            Consumer<MappingProgressEvent> progressCallback) {

        List<CompletableFuture<ProcessingResult>> futures = new ArrayList<>();
        int totalBatches = (int) Math.ceil((double) newFlixes.size() / batchSize);

        LOGGER.info("Processing {} flixes in {} batches of size {}",
                newFlixes.size(), totalBatches, batchSize);

        for (int i = 0; i < newFlixes.size(); i += batchSize) {
            if (cancelRequested.get()) {
                break;
            }

            int batchNum = (i / batchSize) + 1;
            int end = Math.min(i + batchSize, newFlixes.size());
            List<Flix> batch = new ArrayList<>(newFlixes.subList(i, end));

            LOGGER.info("Starting batch {}/{} ({} flixes)", batchNum, totalBatches, batch.size());

            progressCallback.accept(createProgressEvent(
                    "IN_PROGRESS",
                    "IMDB_ENRICHMENT",
                    String.format("Processing batch %d/%d (%d flixes)", batchNum, totalBatches, batch.size()),
                    newFlixes.size(), i, i, 0, 0
            ));

            CompletableFuture<ProcessingResult> future =
                    dataProcessingService.processNewFlixes(batch, repositoryFlixes);

            final int currentBatch = batchNum;
            future.thenAccept(result -> {
                if (result.success()) {
                    LOGGER.info("Batch {}/{} completed successfully ({} flixes)",
                            currentBatch, totalBatches, result.processedCount());

                    progressCallback.accept(createProgressEvent(
                            "IN_PROGRESS",
                            "SAVING",
                            String.format("Completed batch %d/%d", currentBatch, totalBatches),
                            newFlixes.size(), currentBatch * batchSize, currentBatch * batchSize, 0, 0
                    ));
                } else {
                    LOGGER.warn("Batch {}/{} failed: {}",
                            currentBatch, totalBatches, result.errorMessage());
                }

                // Suggest GC after each batch
                System.gc();
            });

            futures.add(future);
        }

        return futures;
    }

    private MappingProgressEvent createProgressEvent(String status, String phase, String message,
                                                       int total, int processed, int success, int failure, int skipped) {
        MappingProgressEvent event = new MappingProgressEvent(status, phase, message);
        event.setTotalFlixes(total);
        event.setProcessedFlixes(processed);
        event.setSuccessCount(success);
        event.setFailureCount(failure);
        event.setSkippedCount(skipped);
        return event;
    }

    private MappingProgressEvent createCompletedEvent(LocalDateTime startTime, LocalDateTime endTime,
                                                        int totalProcessed, int success, int failure, int skipped) {
        MappingProgressEvent event = new MappingProgressEvent(
                "COMPLETED",
                "COMPLETE",
                String.format("Mapping complete! Processed %d flixes", totalProcessed)
        );

        event.setTotalFlixes(totalProcessed);
        event.setProcessedFlixes(totalProcessed);
        event.setSuccessCount(success);
        event.setFailureCount(failure);
        event.setSkippedCount(skipped);

        // Create summary
        MappingProgressEvent.MappingSummary summary = new MappingProgressEvent.MappingSummary();
        summary.setTotalProcessed(totalProcessed);
        summary.setSuccessfulMappings(success);
        summary.setFailedMappings(failure);
        summary.setSkippedMappings(skipped);
        summary.setStartTime(startTime.format(TIME_FORMATTER));
        summary.setEndTime(endTime.format(TIME_FORMATTER));
        summary.setDurationSeconds(Duration.between(startTime, endTime).getSeconds());

        event.setSummary(summary);

        return event;
    }
}