package org.danuja25.cinesurfer.exception;

import java.time.Instant;
import java.util.List;
import jakarta.validation.ValidationException;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ImdbServiceException;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ProcessingException;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.danuja25.cinesurfer.util.ApiError;
import org.danuja25.cinesurfer.util.ApiResponse;
import org.danuja25.cinesurfer.util.ErrorLevel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleRateLimit(RateLimitExceededException e) {
        LOGGER.warn("Rate limit exceeded: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(createErrorResponse("Rate limit exceeded. Please try again later.", HttpStatus.TOO_MANY_REQUESTS.value()));
    }

    @ExceptionHandler(ImdbServiceException.class)
    public ResponseEntity<ApiResponse<Void>> handleImdbService(ImdbServiceException e) {
        LOGGER.error("IMDb service error", e);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(createErrorResponse("External service temporarily unavailable", HttpStatus.SERVICE_UNAVAILABLE.value()));
    }

    @ExceptionHandler(ProcessingException.class)
    public ResponseEntity<ApiResponse<Void>> handleProcessing(ProcessingException e) {
        LOGGER.error("Processing error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse(e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value()));
    }

    @ExceptionHandler(ValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(ValidationException e) {
        LOGGER.debug("Validation error: {}", e.getMessage());
        return ResponseEntity.badRequest()
                .body(createErrorResponse(e.getMessage(), HttpStatus.BAD_REQUEST.value()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGeneral(Exception e) {
        LOGGER.error("Unexpected error", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(createErrorResponse("An unexpected error occurred", HttpStatus.INTERNAL_SERVER_ERROR.value()));
    }

    private ApiResponse<Void> createErrorResponse(String message, int status) {
        return new ApiResponse<>(false, message, null,
                List.of(new ApiError(ErrorLevel.ERROR, message)), status, null, Instant.now().toString());
    }
}
