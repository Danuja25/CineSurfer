package org.danuja25.cinesurfer.lowlatency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Central service for low-latency telemetry.
 * - Producers call recordEvent() to log telemetry.
 * - A background consumer thread drains the RingBuffer and broadcasts to
 * WebSocket clients.
 */
@Service
public class TelemetryService {

    private static final Logger log = LoggerFactory.getLogger(TelemetryService.class);
    private static final int BUFFER_SIZE = 1024; // Power of 2

    private final RingBuffer<CrawlerTelemetryEvent> ringBuffer;
    private final CopyOnWriteArrayList<WebSocketSession> sessions = new CopyOnWriteArrayList<>();
    private final ObjectMapper objectMapper;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private Thread consumerThread;

    public TelemetryService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.ringBuffer = new RingBuffer<>(BUFFER_SIZE, CrawlerTelemetryEvent::new);
    }

    @PostConstruct
    public void start() {
        consumerThread = Thread.ofVirtual().name("telemetry-consumer").start(this::consumeLoop);
        log.info("TelemetryService started with buffer size: {}", BUFFER_SIZE);
    }

    @PreDestroy
    public void stop() {
        running.set(false);
        if (consumerThread != null) {
            consumerThread.interrupt();
        }
        log.info("TelemetryService stopped");
    }

    /**
     * Records a telemetry event. This is the hot path - must be lock-free.
     */
    public void recordEvent(String crawlerName, CrawlerTelemetryEvent.EventType eventType,
            int itemsProcessedTotal, int itemsInBatch, String currentItem) {
        long sequence = ringBuffer.claim();
        try {
            CrawlerTelemetryEvent event = ringBuffer.get(sequence);
            event.set(System.currentTimeMillis(), crawlerName, eventType,
                    itemsProcessedTotal, itemsInBatch, currentItem);
        } finally {
            ringBuffer.publish(sequence);
        }
    }

    /**
     * Registers a WebSocket session to receive telemetry updates.
     */
    public void addSession(WebSocketSession session) {
        sessions.add(session);
        log.info("WebSocket session added: {}", session.getId());
    }

    /**
     * Removes a WebSocket session.
     */
    public void removeSession(WebSocketSession session) {
        sessions.remove(session);
        log.info("WebSocket session removed: {}", session.getId());
    }

    /**
     * Consumer loop - runs on a virtual thread, drains buffer and broadcasts.
     */
    private void consumeLoop() {
        while (running.get()) {
            try {
                if (ringBuffer.hasAvailable()) {
                    long sequence = ringBuffer.nextConsumerSequence();
                    CrawlerTelemetryEvent event = ringBuffer.get(sequence);

                    // Create snapshot for serialization (single allocation per event)
                    CrawlerTelemetryEvent.TelemetrySnapshot snapshot = event.toSnapshot();
                    ringBuffer.markConsumed(sequence);

                    broadcast(snapshot);
                } else {
                    // Yield to avoid busy spinning when idle
                    Thread.sleep(1);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error in telemetry consumer loop", e);
            }
        }
    }

    private void broadcast(CrawlerTelemetryEvent.TelemetrySnapshot snapshot) {
        if (sessions.isEmpty()) {
            return;
        }

        try {
            String json = objectMapper.writeValueAsString(snapshot);
            TextMessage message = new TextMessage(json);

            for (WebSocketSession session : sessions) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(message);
                    } catch (IOException e) {
                        log.warn("Failed to send to session {}: {}", session.getId(), e.getMessage());
                        sessions.remove(session);
                    }
                }
            }
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize telemetry snapshot", e);
        }
    }
}
