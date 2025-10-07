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

    public MapperService(FileService fileService,
                         FlixService flixService,
                         FlixHandler flixHandler,
                         RelevancyHandler relevancyHandler,
                         DataProcessingService dataProcessingService,
                         FileSystemService fileSystemService,
                         SurferProps props,
                         FlixMetrics flixMetrics,
                         @Value("${cinesurfer.file-scanning.batch-size:100}") int batchSize) {
        this.fileService = fileService;
        this.flixService = flixService;
        this.flixHandler = flixHandler;
        this.relevancyHandler = relevancyHandler;
        this.dataProcessingService = dataProcessingService;
        this.fileSystemService = fileSystemService;
        this.props = props;
        this.flixMetrics = flixMetrics;
        this.batchSize = batchSize;
    }

    public void map() {
        var result = performMapping().join();
        LOGGER.info(result.message());
    }

    @Async
    public CompletableFuture<MappingResult> performMapping() {
        mappingLock.lock();
        flixMetrics.incrementActiveJobs();
        try {
            CompletableFuture<List<Flix>> diskScan = fileSystemService.scanFileSystem();
            List<Flix> repositoryFlixes = new ArrayList<>(flixHandler.getAllFlixesWithoutPosterAndCast());
            List<Flix> diskFlixes = diskScan.get();
            List<Flix> newFlixes = identifyNewFlixes(diskFlixes, repositoryFlixes);
            if (newFlixes.isEmpty()) {
                return CompletableFuture.completedFuture(new MappingResult("No new flixes found", 0));
            }
            List<CompletableFuture<ProcessingResult>> batchFutures = processBatches(newFlixes, repositoryFlixes);
            CompletableFuture.allOf(batchFutures.toArray(new CompletableFuture[0])).join();
            return CompletableFuture.completedFuture(new MappingResult("Successfully processed", newFlixes.size()));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Mapping interrupted", e);
            return CompletableFuture.completedFuture(new MappingResult("Mapping interrupted", 0));
        } catch (Exception e) {
            LOGGER.error("Mapping failed", e);
            return CompletableFuture.completedFuture(new MappingResult("Mapping failed: " + e.getMessage(), 0));
        } finally {
            flixMetrics.decrementActiveJobs();
            mappingLock.unlock();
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
        return fileService.refreshFromDisk(flixHandler, diskFlixes, repositoryFlixes, includeIncomplete);
    }

    private List<CompletableFuture<ProcessingResult>> processBatches(List<Flix> newFlixes, List<Flix> repositoryFlixes) {
        List<CompletableFuture<ProcessingResult>> futures = new ArrayList<>();
        for (int i = 0; i < newFlixes.size(); i += batchSize) {
            int end = Math.min(i + batchSize, newFlixes.size());
            List<Flix> batch = new ArrayList<>(newFlixes.subList(i, end));
            CompletableFuture<ProcessingResult> future = dataProcessingService.processNewFlixes(batch, repositoryFlixes);
            future.thenAccept(result -> {
                if (!result.success()) {
                    LOGGER.warn("Batch processing failed: {}", result.errorMessage());
                }
            });
            futures.add(future);
        }
        return futures;
    }
}
