package org.danuja25.cinesurfer.datatransfer;

import java.time.LocalDateTime;

/**
 * Event for tracking mapping progress
 */
public class MappingProgressEvent {
    private String status; // STARTED, IN_PROGRESS, COMPLETED, FAILED
    private String phase; // SCANNING, IDENTIFYING, GROQ_ENRICHMENT, IMDB_ENRICHMENT, SAVING, COMPLETE
    private int totalFlixes;
    private int processedFlixes;
    private int successCount;
    private int failureCount;
    private int skippedCount;
    private String currentFlix;
    private String message;
    private LocalDateTime timestamp;
    private MappingSummary summary;

    public MappingProgressEvent() {
        this.timestamp = LocalDateTime.now();
    }

    public MappingProgressEvent(String status, String phase, String message) {
        this();
        this.status = status;
        this.phase = phase;
        this.message = message;
    }

    // Getters and Setters
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPhase() {
        return phase;
    }

    public void setPhase(String phase) {
        this.phase = phase;
    }

    public int getTotalFlixes() {
        return totalFlixes;
    }

    public void setTotalFlixes(int totalFlixes) {
        this.totalFlixes = totalFlixes;
    }

    public int getProcessedFlixes() {
        return processedFlixes;
    }

    public void setProcessedFlixes(int processedFlixes) {
        this.processedFlixes = processedFlixes;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailureCount() {
        return failureCount;
    }

    public void setFailureCount(int failureCount) {
        this.failureCount = failureCount;
    }

    public int getSkippedCount() {
        return skippedCount;
    }

    public void setSkippedCount(int skippedCount) {
        this.skippedCount = skippedCount;
    }

    public String getCurrentFlix() {
        return currentFlix;
    }

    public void setCurrentFlix(String currentFlix) {
        this.currentFlix = currentFlix;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public MappingSummary getSummary() {
        return summary;
    }

    public void setSummary(MappingSummary summary) {
        this.summary = summary;
    }

    public int getPercentComplete() {
        if (totalFlixes == 0) return 0;
        return (int) ((processedFlixes * 100.0) / totalFlixes);
    }

    public static class MappingSummary {
        private int totalProcessed;
        private int successfulMappings;
        private int failedMappings;
        private int skippedMappings;
        private long durationSeconds;
        private String startTime;
        private String endTime;

        // Getters and Setters
        public int getTotalProcessed() {
            return totalProcessed;
        }

        public void setTotalProcessed(int totalProcessed) {
            this.totalProcessed = totalProcessed;
        }

        public int getSuccessfulMappings() {
            return successfulMappings;
        }

        public void setSuccessfulMappings(int successfulMappings) {
            this.successfulMappings = successfulMappings;
        }

        public int getFailedMappings() {
            return failedMappings;
        }

        public void setFailedMappings(int failedMappings) {
            this.failedMappings = failedMappings;
        }

        public int getSkippedMappings() {
            return skippedMappings;
        }

        public void setSkippedMappings(int skippedMappings) {
            this.skippedMappings = skippedMappings;
        }

        public long getDurationSeconds() {
            return durationSeconds;
        }

        public void setDurationSeconds(long durationSeconds) {
            this.durationSeconds = durationSeconds;
        }

        public String getStartTime() {
            return startTime;
        }

        public void setStartTime(String startTime) {
            this.startTime = startTime;
        }

        public String getEndTime() {
            return endTime;
        }

        public void setEndTime(String endTime) {
            this.endTime = endTime;
        }
    }
}