package org.danuja25.cinesurfer.lowlatency;

/**
 * A mutable, reusable event object for crawler telemetry.
 * This is placed in the RingBuffer and reused to avoid GC.
 */
public class CrawlerTelemetryEvent {

    private long timestamp;
    private String crawlerName;
    private int itemsProcessedTotal;
    private int itemsInBatch;
    private String currentItem;
    private EventType eventType;

    public enum EventType {
        STARTED,
        PROGRESS,
        ITEM_FOUND,
        ERROR,
        COMPLETED
    }

    /**
     * Resets and populates the event with new data.
     * Call this instead of creating new objects.
     */
    public void set(long timestamp, String crawlerName, EventType eventType,
            int itemsProcessedTotal, int itemsInBatch, String currentItem) {
        this.timestamp = timestamp;
        this.crawlerName = crawlerName;
        this.eventType = eventType;
        this.itemsProcessedTotal = itemsProcessedTotal;
        this.itemsInBatch = itemsInBatch;
        this.currentItem = currentItem;
    }

    // Getters for serialization
    public long getTimestamp() {
        return timestamp;
    }

    public String getCrawlerName() {
        return crawlerName;
    }

    public int getItemsProcessedTotal() {
        return itemsProcessedTotal;
    }

    public int getItemsInBatch() {
        return itemsInBatch;
    }

    public String getCurrentItem() {
        return currentItem;
    }

    public EventType getEventType() {
        return eventType;
    }

    /**
     * Creates a snapshot copy for thread-safe serialization.
     * This is the ONLY allocation in the hot path.
     */
    public TelemetrySnapshot toSnapshot() {
        return new TelemetrySnapshot(timestamp, crawlerName, eventType, itemsProcessedTotal, itemsInBatch, currentItem);
    }

    /**
     * Immutable snapshot for serialization to JSON/WebSocket.
     */
    public record TelemetrySnapshot(
            long timestamp,
            String crawlerName,
            EventType eventType,
            int itemsProcessedTotal,
            int itemsInBatch,
            String currentItem) {
    }
}
