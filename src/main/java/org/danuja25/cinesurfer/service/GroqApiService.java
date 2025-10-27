package org.danuja25.cinesurfer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GroqApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroqApiService.class);
    private static final String GROQ_API_URL = "https://api.groq.com/openai/v1/chat/completions";

    private static final int MAX_RETRIES = 3;
    private static final Duration RETRY_DELAY = Duration.ofSeconds(5);

    private final WebClient webClient;
    private final ObjectMapper objectMapper;
    private final String groqApiKey;

    public GroqApiService(WebClient.Builder webClientBuilder,
                          ObjectMapper objectMapper,
                          @Value("${cinesurfer.groq.api-key:}") String groqApiKey) {
        this.webClient = webClientBuilder.baseUrl(GROQ_API_URL).build();
        this.objectMapper = objectMapper;
        this.groqApiKey = groqApiKey;
    }

    public FlixMetadata extractMetadataFromPath(String filePath) {
        if (groqApiKey == null || groqApiKey.isBlank()) {
            LOGGER.warn("Groq API key not configured. Cannot extract metadata.");
            return null;
        }

        if (filePath == null || filePath.isBlank()) {
            LOGGER.warn("Empty file path provided");
            return null;
        }

        try {
            String prompt = buildPrompt(filePath);
            Map<String, Object> requestBody = buildRequestBody(prompt);

            LOGGER.debug("Sending request to Groq API for path: {}", filePath);

            String response = webClient.post()
                    .header("Authorization", "Bearer " + groqApiKey)
                    .header("Content-Type", "application/json")
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(String.class)
                    .retryWhen(Retry.backoff(MAX_RETRIES, RETRY_DELAY)
                            .filter(this::isRetryableError)
                            .doBeforeRetry(retrySignal ->
                                    LOGGER.warn("Retrying Groq API call (attempt {})",
                                            retrySignal.totalRetries() + 1)))
                    .block();

            return parseResponse(response, filePath);

        } catch (WebClientResponseException.TooManyRequests e) {
            LOGGER.error("Rate limit exceeded for Groq API. Path: {}", filePath);
            return null;
        } catch (Exception e) {
            LOGGER.error("Failed to extract metadata from path: {}", filePath, e);
            return null;
        }
    }

    private String buildPrompt(String filePath) {
        return String.format("""
                Extract the movie or TV series name and release year from this file path.
                
                File path: %s
                
                Rules:
                1. Remove file extensions, quality indicators (1080p, 720p, BluRay, WEBRip, etc.)
                2. Remove group tags (YTS, RARBG, etc.)
                3. Remove special characters and replace dots/underscores with spaces
                4. Extract the 4-digit year (typically 1900-2099)
                5. Clean up the title to be human-readable
                
                Return ONLY a JSON object in this exact format:
                {"name": "Movie or TV Series Name", "year": 2023}
                
                If you cannot determine the name or year with confidence, return:
                {"name": null, "year": null}
                
                Do not include any explanation or additional text.
                """, filePath);
    }

    private Map<String, Object> buildRequestBody(String prompt) {
        Map<String, Object> message = new HashMap<>();
        message.put("role", "user");
        message.put("content", prompt);

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "llama-3.1-70b-versatile"); // Fast and accurate model
        requestBody.put("messages", List.of(message));
        requestBody.put("temperature", 0.1); // Low temperature for consistent extraction
        requestBody.put("max_tokens", 200); // Short response expected
        requestBody.put("top_p", 1);

        return requestBody;
    }

    private FlixMetadata parseResponse(String response, String originalPath) {
        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode choices = root.path("choices");

            if (choices.isEmpty()) {
                LOGGER.warn("No choices in Groq response for path: {}", originalPath);
                return null;
            }

            String content = choices.get(0)
                    .path("message")
                    .path("content")
                    .asText();

            // Extract JSON from response (in case there's extra text)
            String jsonContent = extractJson(content);
            JsonNode metadata = objectMapper.readTree(jsonContent);

            String name = metadata.path("name").asText(null);
            Integer year = metadata.path("year").isNull() ? null : metadata.path("year").asInt();

            if (name == null || year == null) {
                LOGGER.warn("Could not extract name or year from path: {}", originalPath);
                return null;
            }

            // Validate year range
            if (year < 1900 || year > 2099) {
                LOGGER.warn("Extracted year {} is out of valid range for path: {}", year, originalPath);
                return null;
            }

            LOGGER.info("Extracted metadata - Name: '{}', Year: {} from path: {}",
                    name, year, originalPath);

            return new FlixMetadata(name, year);

        } catch (Exception e) {
            LOGGER.error("Failed to parse Groq API response for path: {}", originalPath, e);
            return null;
        }
    }

    private String extractJson(String content) {
        int start = content.indexOf('{');
        int end = content.lastIndexOf('}');

        if (start >= 0 && end > start) {
            return content.substring(start, end + 1);
        }

        return content;
    }

    private boolean isRetryableError(Throwable throwable) {
        if (throwable instanceof WebClientResponseException ex) {
            int statusCode = ex.getStatusCode().value();
            // Retry on 429 (Too Many Requests) and 5xx errors
            return statusCode == 429 || statusCode >= 500;
        }
        return false;
    }

    public static class FlixMetadata {
        private final String name;
        private final Integer year;

        public FlixMetadata(String name, Integer year) {
            this.name = name;
            this.year = year;
        }

        public String getName() {
            return name;
        }

        public Integer getYear() {
            return year;
        }

        @Override
        public String toString() {
            return "FlixMetadata{name='" + name + "', year=" + year + '}';
        }
    }
}