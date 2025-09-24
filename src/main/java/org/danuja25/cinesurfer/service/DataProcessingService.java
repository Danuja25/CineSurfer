package org.danuja25.cinesurfer.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import org.apache.commons.lang3.StringUtils;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.ProcessingResult;
import org.danuja25.cinesurfer.metrics.FlixMetrics;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.danuja25.cinesurfer.crawler.YTSCrawler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DataProcessingService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataProcessingService.class);

    private final FlixService flixService;
    private final YTSCrawler ytsCrawler;
    private final ImdbFacade imdbFacade;
    private final DataEnrichmentService dataEnrichmentService;
    private final FlixHandler flixHandler;
    private final FlixMetrics flixMetrics;

    public DataProcessingService(FlixService flixService,
                                 YTSCrawler ytsCrawler,
                                 ImdbFacade imdbFacade,
                                 DataEnrichmentService dataEnrichmentService,
                                 FlixHandler flixHandler,
                                 FlixMetrics flixMetrics) {
        this.flixService = flixService;
        this.ytsCrawler = ytsCrawler;
        this.imdbFacade = imdbFacade;
        this.dataEnrichmentService = dataEnrichmentService;
        this.flixHandler = flixHandler;
        this.flixMetrics = flixMetrics;
    }

    @Async
    public CompletableFuture<ProcessingResult> processNewFlixes(List<Flix> newFlixes, List<Flix> repositoryFlixes) {
        try {
            enrichMovieDetails(newFlixes);
            synchronized (repositoryFlixes) {
                deDuplicate(repositoryFlixes, newFlixes);
                repositoryFlixes.addAll(newFlixes);
            }
            imdbFacade.fillFlixData(newFlixes);
            dataEnrichmentService.enrichFlixData(newFlixes).join();
            flixHandler.saveAll(newFlixes);
            newFlixes.forEach(flix -> flixMetrics.incrementProcessedFlix());
            return CompletableFuture.completedFuture(new ProcessingResult(true, newFlixes.size(), null));
        } catch (Exception e) {
            LOGGER.error("Failed to process new flixes", e);
            return CompletableFuture.completedFuture(new ProcessingResult(false, 0, e.getMessage())) ;
        }
    }

    private void enrichMovieDetails(List<Flix> flixes) {
        if (flixes.isEmpty()) {
            return;
        }
        flixService.getSeries(flixes);
        ytsCrawler.getYTSMovies(flixes);
        ytsCrawler.getRarbgMovies(flixes);
        ytsCrawler.getPSAMovies(flixes);
        ytsCrawler.getMovies(flixes);
    }

    private void deDuplicate(List<Flix> repositoryFlixes, List<Flix> newFlixes) {
        HashMap<String, Flix> repoFlixMap = new HashMap<>();
        List<Flix> duplicates = new ArrayList<>();
        repositoryFlixes.stream()
                .filter(flix -> StringUtils.isNotBlank(flix.getImdbId()))
                .forEach(flix -> repoFlixMap.put(flix.getImdbId(), flix));
        newFlixes.stream()
                .filter(Objects::nonNull)
                .filter(flix -> StringUtils.isNotBlank(flix.getImdbId()))
                .filter(flix -> repoFlixMap.containsKey(flix.getImdbId()))
                .forEach(flix -> duplicates.add(flix));
        newFlixes.removeAll(duplicates);
    }
}
