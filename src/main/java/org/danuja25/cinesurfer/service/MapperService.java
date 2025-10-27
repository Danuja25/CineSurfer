package org.danuja25.cinesurfer.service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.locks.ReentrantLock;

import org.danuja25.cinesurfer.dataaccess.model.SurferProps;
import org.danuja25.cinesurfer.datatransfer.Flix;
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

import static java.util.Objects.nonNull;

@Service
public class MapperService {

    private static final Logger LOGGER = LoggerFactory.getLogger(MapperService.class);

    private final FileService fileService;
    private final FlixService flixService;
    private final FlixHandler flixHandler;
    private final RelevancyHandler relevancyHandler;
    private final DataProcessingService dataProcessingService;
    private final FileSystemService fileSystemService;
    private final SurferProps props;
    private final FlixMetrics flixMetrics;
    private final ReentrantLock mappingLock = new ReentrantLock(true);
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

    @Async
    public CompletableFuture<MappingResult> performMapping() {
        if (!mappingLock.tryLock()) {
            LOGGER.warn("Mapping already in progress, skipping");
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping already in progress", 0)
            );
        }

        flixMetrics.incrementActiveJobs();
        int totalProcessed = 0;

        try {
            LOGGER.info("Starting file system scan...");
            CompletableFuture<List<Flix>> diskScan = fileSystemService.scanFileSystem();
            List<Flix> diskFlixes = diskScan.get();

            LOGGER.info("File system scan complete. Found {} flixes on disk", diskFlixes.size());

            LOGGER.info("Loading existing flixes from repository...");
            List<Flix> repositoryFlixes = new ArrayList<>(
                    flixHandler.getAllFlixesWithoutPosterAndCast()
            );
            LOGGER.info("Loaded {} flixes from repository", repositoryFlixes.size());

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
                return CompletableFuture.completedFuture(
                        new MappingResult("No new flixes found", 0)
                );
            }

            LOGGER.info("Found {} new flixes to process", newFlixes.size());

            List<CompletableFuture<ProcessingResult>> batchFutures = processBatches(
                    newFlixes,
                    repositoryFlixes
            );

            for (CompletableFuture<ProcessingResult> future : batchFutures) {
                try {
                    ProcessingResult result = future.get();
                    if (result.success()) {
                        totalProcessed += result.processedCount();
                    } else {
                        LOGGER.warn("Batch processing failed: {}", result.errorMessage());
                    }
                } catch (Exception e) {
                    LOGGER.error("Error waiting for batch completion", e);
                }
            }

            LOGGER.info("Mapping complete. Processed {} flixes", totalProcessed);
            return CompletableFuture.completedFuture(
                    new MappingResult("Successfully processed", totalProcessed)
            );

        } catch (OutOfMemoryError e) {
            LOGGER.error("Out of memory during mapping. Processed {} flixes before failure",
                    totalProcessed);
            return CompletableFuture.completedFuture(
                    new MappingResult("Out of memory after processing " + totalProcessed + " flixes",
                            totalProcessed)
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Mapping interrupted. Processed {} flixes", totalProcessed);
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping interrupted", totalProcessed)
            );
        } catch (Exception e) {
            LOGGER.error("Mapping failed after processing {} flixes", totalProcessed, e);
            return CompletableFuture.completedFuture(
                    new MappingResult("Mapping failed: " + e.getMessage(), totalProcessed)
            );
        } finally {
            flixMetrics.decrementActiveJobs();
            mappingLock.unlock();
            System.gc();
        }
    }

//    public void downloadPosters() {
//        var pendingPosterList = flixService.getAllFlixEntities().stream().filter(flix -> isNull(flix.getPoster()) && nonNull(flix.getImdbId())).toList();
//        posterCrawler.downloadPosters(pendingPosterList);
//    }
//
//    public void downloadCastPhotos() {
//        var pendingPhotoList = castService.getAllCastMemberEntities().stream().filter(member -> isNull(member.getPhoto()) && nonNull(member.getImdbId())).toList();
//        photoCrawler.downloadPosters(pendingPhotoList);
//    }

    public void mapImdbIds() {
        flixService.populateImdbIds();
    }

    public void mapCastAndTags() {
        flixService.populateCastAndTags();
    }

    public void calculateRelevancies() {
        relevancyHandler.calculateRelevancies();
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

    private List<CompletableFuture<ProcessingResult>> processBatches(List<Flix> newFlixes, List<Flix> repositoryFlixes) {
        List<CompletableFuture<ProcessingResult>> futures = new ArrayList<>();
        int totalBatches = (int) Math.ceil((double) newFlixes.size() / batchSize);

        LOGGER.info("Processing {} flixes in {} batches of size {}",
                newFlixes.size(), totalBatches, batchSize);

        for (int i = 0; i < newFlixes.size(); i += batchSize) {
            int batchNum = (i / batchSize) + 1;
            int end = Math.min(i + batchSize, newFlixes.size());
            List<Flix> batch = new ArrayList<>(newFlixes.subList(i, end));

            LOGGER.info("Starting batch {}/{} ({} flixes)", batchNum, totalBatches, batch.size());

            CompletableFuture<ProcessingResult> future =
                    dataProcessingService.processNewFlixes(batch, repositoryFlixes);

            future.thenAccept(result -> {
                if (result.success()) {
                    LOGGER.info("Batch {}/{} completed successfully ({} flixes)",
                            batchNum, totalBatches, result.processedCount());
                } else {
                    LOGGER.warn("Batch {}/{} failed: {}",
                            batchNum, totalBatches, result.errorMessage());
                }

                // Suggest GC after each batch
                System.gc();
            });

            futures.add(future);
        }

        return futures;
    }
}