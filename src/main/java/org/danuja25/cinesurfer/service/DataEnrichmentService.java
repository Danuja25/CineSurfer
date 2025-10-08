package org.danuja25.cinesurfer.service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.apache.commons.lang3.StringUtils;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class DataEnrichmentService {

    private static final Logger LOGGER = LoggerFactory.getLogger(DataEnrichmentService.class);

    private final ImdbFacade imdbFacade;
    private ExecutorService executorService;

    public DataEnrichmentService(ImdbFacade imdbFacade) {
        this.imdbFacade = imdbFacade;
    }

    @PostConstruct
    public void init() {
        this.executorService = Executors.newFixedThreadPool(5);
    }

    @PreDestroy
    public void shutdown() {
        if (executorService != null) {
            executorService.shutdownNow();
        }
    }

    public CompletableFuture<Void> enrichFlixData(List<Flix> flixes) {
        var unsuccessfulLinks = new ArrayList<String>();
        List<CompletableFuture<Void>> futures = flixes.stream()
                .map((Flix flix) -> enrichSingleFlix(flix, unsuccessfulLinks))
                .toList();
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    private CompletableFuture<Void> enrichSingleFlix(Flix flix, ArrayList<String> unsuccessfulLinks) {
        return CompletableFuture.runAsync(() -> {
            try {
                System.out.println("Retrieving data for " + flix.getName());
                imdbFacade.enrichFlixData(flix, unsuccessfulLinks);
            } catch (Exception e) {
                System.out.println("Failed to enrich flix: " + flix.getName());
                LOGGER.error("Failed to enrich flix: {}", flix.getName(), e);
            }
        }, executorService);
    }
}
