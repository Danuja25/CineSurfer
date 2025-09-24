package org.danuja25.cinesurfer.exception;

public final class CineSurferExceptions {

    private CineSurferExceptions() {
    }

    public static class RateLimitExceededException extends RuntimeException {
        public RateLimitExceededException(String message) {
            super(message);
        }
    }

    public static class ImdbServiceException extends RuntimeException {
        public ImdbServiceException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    public static class ProcessingException extends RuntimeException {
        public ProcessingException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
