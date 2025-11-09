package org.danuja25.cinesurfer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.danuja25.cinesurfer.datatransfer.FlixMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

/**
 * Service for extracting movie/TV metadata from file paths using Groq AI.
 * Uses Spring AI's ChatClient for OpenAI-compatible API interactions.
 */
@Service
public class GroqApiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroqApiService.class);

    private final ChatClient groqChatClient;
    private final ObjectMapper objectMapper;
    private final boolean groqEnabled;

    private static final String EXTRACTION_PROMPT_TEMPLATE = """
            Extract the movie or TV series name and release year from this file path.
            
            File path: {filePath}
            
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
            """;

    public GroqApiService(
            ChatClient groqChatClient,
            ObjectMapper objectMapper,
            @Value("${cinesurfer.groq.enabled:true}") boolean groqEnabled) {
        this.groqChatClient = groqChatClient;
        this.objectMapper = objectMapper;
        this.groqEnabled = groqEnabled;
    }

    @Retryable(
            maxAttempts = 3,
            backoff = @Backoff(delay = 2000, multiplier = 2),
            retryFor = {RuntimeException.class}
    )
    public FlixMetadata extractMetadataFromPath(String filePath) {
        if (!groqEnabled) {
            LOGGER.debug("Groq API is disabled");
            return null;
        }

        if (filePath == null || filePath.isBlank()) {
            LOGGER.warn("Empty file path provided");
            return null;
        }

        try {
            LOGGER.debug("Extracting metadata from path: {}", filePath);

            String prompt = EXTRACTION_PROMPT_TEMPLATE.replace("{filePath}", filePath);

            // Use ChatClient for fluent API
            String response = groqChatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();

            return parseMetadataResponse(response, filePath);

        } catch (Exception e) {
            LOGGER.error("Failed to extract metadata from path: {}", filePath, e);
            throw new RuntimeException("Groq API call failed", e);
        }
    }

    public java.util.List<FlixMetadata> extractMetadataBatch(java.util.List<String> filePaths) {
        if (!groqEnabled || filePaths == null || filePaths.isEmpty()) {
            return java.util.Collections.emptyList();
        }

        LOGGER.info("Starting batch extraction for {} file paths", filePaths.size());

        return filePaths.stream()
                .map(this::extractMetadataFromPath)
                .filter(java.util.Objects::nonNull)
                .toList();
    }

    private FlixMetadata parseMetadataResponse(String response, String originalPath) {
        try {
            // Extract JSON from response (handles cases where model adds explanatory text)
            String jsonContent = extractJson(response);

            JsonNode metadata = objectMapper.readTree(jsonContent);

            String name = metadata.path("name").isNull() ?
                    null : metadata.path("name").asText();
            Integer year = metadata.path("year").isNull() ?
                    null : metadata.path("year").asInt();

            if (name == null || year == null) {
                LOGGER.warn("Could not extract name or year from path: {}", originalPath);
                return null;
            }

            // Validate year range
            if (year < 1900 || year > 2099) {
                LOGGER.warn("Extracted year {} is out of valid range for path: {}",
                        year, originalPath);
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
}