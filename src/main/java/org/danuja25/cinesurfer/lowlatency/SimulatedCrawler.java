package org.danuja25.cinesurfer.lowlatency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * A simulated crawler that generates high-frequency telemetry events.
 * Use this for demo/testing of the low-latency telemetry pipeline.
 */
@Component
public class SimulatedCrawler {

    private static final Logger log = LoggerFactory.getLogger(SimulatedCrawler.class);
    private static final String CRAWLER_NAME = "SimulatedCrawler";
    private static final String[] SAMPLE_MOVIES = {
            "The Matrix", "Inception", "Interstellar", "Pulp Fiction",
            "The Dark Knight", "Fight Club", "Forrest Gump", "The Godfather"
    };

    private final TelemetryService telemetryService;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private Thread simulationThread;

    public SimulatedCrawler(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    /**
     * Starts the simulation. Call from a controller or scheduled task.
     *
     * @param batchSize Number of items per batch
     * @param delayMs   Delay between events in milliseconds
     */
    public void start(int batchSize, long delayMs) {
        if (running.compareAndSet(false, true)) {
            simulationThread = Thread.ofVirtual().name("simulated-crawler")
                    .start(() -> runSimulation(batchSize, delayMs));
            log.info("SimulatedCrawler started with batchSize={}, delayMs={}", batchSize, delayMs);
        }
    }

    /**
     * Stops the simulation.
     */
    public void stop() {
        running.set(false);
        if (simulationThread != null) {
            simulationThread.interrupt();
        }
        log.info("SimulatedCrawler stopped");
    }

    public boolean isRunning() {
        return running.get();
    }

    private void runSimulation(int batchSize, long delayMs) {
        Random random = new Random();
        int totalProcessed = 0;

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.STARTED, 0, 0, "");

        try {
            while (running.get()) {
                int itemsInBatch = random.nextInt(batchSize) + 1;

                for (int i = 0; i < itemsInBatch && running.get(); i++) {
                    totalProcessed++;
                    String movie = SAMPLE_MOVIES[random.nextInt(SAMPLE_MOVIES.length)];

                    telemetryService.recordEvent(
                            CRAWLER_NAME,
                            CrawlerTelemetryEvent.EventType.ITEM_FOUND,
                            totalProcessed,
                            i + 1,
                            movie);

                    if (delayMs > 0) {
                        Thread.sleep(delayMs);
                    }
                }

                // Progress update after batch
                telemetryService.recordEvent(
                        CRAWLER_NAME,
                        CrawlerTelemetryEvent.EventType.PROGRESS,
                        totalProcessed,
                        itemsInBatch,
                        "");

                // Simulate batch delay
                Thread.sleep(delayMs * 2);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.COMPLETED, totalProcessed, 0, "");
    }
}
