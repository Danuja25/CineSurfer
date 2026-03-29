package org.danuja25.cinesurfer.controller;

import java.util.HashMap;
import java.util.Map;
import org.danuja25.cinesurfer.service.RateLimitingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rate-limits")
public class RateLimitController {

    private final RateLimitingService rateLimitingService;

    public RateLimitController(RateLimitingService rateLimitingService) {
        this.rateLimitingService = rateLimitingService;
    }

    /**
     * Get current rate limit status for all hosts
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, RateLimitStatus>> getRateLimitStatus() {
        Map<String, RateLimitStatus> status = new HashMap<>();

        // Check common hosts
        status.put("imdb.com", new RateLimitStatus(
                "imdb.com",
                rateLimitingService.getAvailableTokens("imdb.com"),
                "IMDb scraping operations"
        ));

        status.put("yts.mx", new RateLimitStatus(
                "yts.mx",
                rateLimitingService.getAvailableTokens("yts.mx"),
                "YTS movie lookup operations"
        ));

        return ResponseEntity.ok(status);
    }

    /**
     * Get rate limit status for a specific host
     */
    @GetMapping("/status/{host}")
    public ResponseEntity<RateLimitStatus> getRateLimitStatusForHost(@PathVariable String host) {
        long availableTokens = rateLimitingService.getAvailableTokens(host);
        return ResponseEntity.ok(new RateLimitStatus(host, availableTokens, null));
    }

    /**
     * Reset rate limiter for a specific host (admin only)
     */
    @PostMapping("/reset/{host}")
    public ResponseEntity<Map<String, String>> resetRateLimit(@PathVariable String host) {
        rateLimitingService.resetBucket(host);
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "Rate limiter reset for host: " + host
        ));
    }

    /**
     * Reset all rate limiters (admin only)
     */
    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetAllRateLimits() {
        rateLimitingService.resetBucket("imdb.com");
        rateLimitingService.resetBucket("yts.mx");
        return ResponseEntity.ok(Map.of(
                "status", "success",
                "message", "All rate limiters reset"
        ));
    }

    // DTO for rate limit status
    public record RateLimitStatus(
            String host,
            long availableTokens,
            String description
    ) {}
}
