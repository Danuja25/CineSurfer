package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.MappingProgressEvent;
import org.danuja25.cinesurfer.service.MapperService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.danuja25.cinesurfer.util.EndpointNaming.MAPPING;

@RestController
@RequestMapping(MAPPING)
public class MappingController {

    private static final Logger LOGGER = LoggerFactory.getLogger(MappingController.class);

    @Autowired
    private MapperService mapperService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Start the mapping process
     */
    @PostMapping("/start")
    @PreAuthorize("hasRole('EDITOR') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> startMapping() {
        LOGGER.info("Received request to start mapping process");

        // Send initial progress event
        MappingProgressEvent startEvent = new MappingProgressEvent(
                "STARTED",
                "INITIALIZING",
                "Starting mapping process..."
        );
        sendProgressUpdate(startEvent);

        // Start mapping asynchronously
        CompletableFuture.runAsync(() -> {
            try {
                mapperService.performMappingWithProgress(this::sendProgressUpdate);
            } catch (Exception e) {
                LOGGER.error("Mapping process failed", e);
                MappingProgressEvent errorEvent = new MappingProgressEvent(
                        "FAILED",
                        "ERROR",
                        "Mapping failed: " + e.getMessage()
                );
                sendProgressUpdate(errorEvent);
            }
        });

        return ResponseEntity.ok(Map.of(
                "status", "started",
                "message", "Mapping process initiated. Connect to WebSocket for progress updates."
        ));
    }

    /**
     * Get current mapping status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getMappingStatus() {
        boolean isRunning = mapperService.isMappingInProgress();
        return ResponseEntity.ok(Map.of(
                "isRunning", isRunning,
                "message", isRunning ? "Mapping in progress" : "No mapping running"
        ));
    }

    /**
     * Cancel the current mapping process
     */
    @PostMapping("/cancel")
    @PreAuthorize("hasRole('EDITOR') or hasRole('ADMIN')")
    public ResponseEntity<Map<String, String>> cancelMapping() {
        LOGGER.info("Received request to cancel mapping process");

        boolean cancelled = mapperService.cancelMapping();

        if (cancelled) {
            MappingProgressEvent cancelEvent = new MappingProgressEvent(
                    "CANCELLED",
                    "CANCELLED",
                    "Mapping process cancelled by user"
            );
            sendProgressUpdate(cancelEvent);

            return ResponseEntity.ok(Map.of(
                    "status", "cancelled",
                    "message", "Mapping process cancelled"
            ));
        } else {
            return ResponseEntity.ok(Map.of(
                    "status", "not_running",
                    "message", "No mapping process is currently running"
            ));
        }
    }

    /**
     * Send progress update via WebSocket
     */
    private void sendProgressUpdate(MappingProgressEvent event) {
        messagingTemplate.convertAndSend("/topic/mapping-progress", event);
        LOGGER.debug("Sent progress update: {} - {}", event.getPhase(), event.getMessage());
    }
}