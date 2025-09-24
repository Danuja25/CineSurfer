package org.danuja25.cinesurfer.datatransfer;

public record ProcessingResult(boolean success, int processedCount, String errorMessage) {
}
