package org.danuja25.cinesurfer.service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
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
        List<CompletableFuture<Void>> futures = flixes.stream()
                .map(this::enrichSingleFlix)
                .toList();
        return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
    }

    private CompletableFuture<Void> enrichSingleFlix(Flix flix) {
        return CompletableFuture.runAsync(() -> {
            try {
                imdbFacade.enrichFlixData(flix);
            } catch (Exception e) {
                LOGGER.error("Failed to enrich flix: {}", flix.getName(), e);
            }
        }, executorService);
    }
}
