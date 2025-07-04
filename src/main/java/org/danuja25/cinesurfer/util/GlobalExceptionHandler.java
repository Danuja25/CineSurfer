package org.danuja25.cinesurfer.util;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ApiResponse<Object> handleException(HttpServletRequest request, Exception e) {
        return new ApiResponse<>(false, e.getMessage(), null, null, 500, request.getRequestURI(), LocalDateTime.now().toLocalTime().toString());
    }
}
