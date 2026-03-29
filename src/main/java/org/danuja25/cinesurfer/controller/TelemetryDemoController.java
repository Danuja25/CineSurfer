package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.lowlatency.SimulatedCrawler;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller to trigger the simulated crawler for telemetry demo.
 */
@RestController
@RequestMapping("/api/telemetry/demo")
public class TelemetryDemoController {

    private final SimulatedCrawler simulatedCrawler;

    public TelemetryDemoController(SimulatedCrawler simulatedCrawler) {
        this.simulatedCrawler = simulatedCrawler;
    }

    /**
     * Starts the simulated crawler.
     *
     * @param batchSize Number of items per batch (default 10)
     * @param delayMs   Delay between events in ms (default 100)
     */
    @PostMapping("/start")
    public ResponseEntity<Map<String, Object>> start(
            @RequestParam(defaultValue = "10") int batchSize,
            @RequestParam(defaultValue = "100") long delayMs) {

        if (simulatedCrawler.isRunning()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "error",
                    "message", "Simulation is already running"));
        }

        simulatedCrawler.start(batchSize, delayMs);
        return ResponseEntity.ok(Map.of(
                "status", "started",
                "batchSize", batchSize,
                "delayMs", delayMs));
    }

    /**
     * Stops the simulated crawler.
     */
    @PostMapping("/stop")
    public ResponseEntity<Map<String, String>> stop() {
        simulatedCrawler.stop();
        return ResponseEntity.ok(Map.of("status", "stopped"));
    }

    /**
     * Gets the current status.
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        return ResponseEntity.ok(Map.of(
                "running", simulatedCrawler.isRunning()));
    }
}
