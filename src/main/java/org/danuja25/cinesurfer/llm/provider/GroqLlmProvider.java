package org.danuja25.cinesurfer.llm.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Groq implementation of the LLM provider using LangChain4j.
 * Uses the OpenAI-compatible API that Groq provides.
 * 
 * Includes automatic daily rate limit detection - when a daily token limit
 * is reached, requests are paused until the next day (UTC).
 */
@Component
public class GroqLlmProvider implements LlmProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroqLlmProvider.class);

    // Pattern to detect daily rate limit errors
    private static final String DAILY_RATE_LIMIT_PATTERN = "tokens per day";

    private final ChatLanguageModel chatModel;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    // Track the date when daily rate limit was hit (null means not paused)
    private final AtomicReference<LocalDate> dailyLimitHitDate = new AtomicReference<>(null);

    public GroqLlmProvider(
            @Value("${cinesurfer.groq.api-key:}") String apiKey,
            @Value("${cinesurfer.groq.base-url:https://api.groq.com/openai/v1}") String baseUrl,
            @Value("${cinesurfer.groq.model:llama-3.1-70b-versatile}") String model,
            @Value("${cinesurfer.groq.temperature:0.7}") Double temperature,
            @Value("${cinesurfer.groq.max-tokens:1024}") Integer maxTokens,
            @Value("${cinesurfer.groq.enabled:false}") boolean enabled,
            ObjectMapper objectMapper) {

        this.enabled = enabled && apiKey != null && !apiKey.isBlank();
        this.objectMapper = objectMapper;

        if (this.enabled) {
            this.chatModel = OpenAiChatModel.builder()
                    .apiKey(apiKey)
                    .baseUrl(baseUrl)
                    .modelName(model)
                    .temperature(temperature)
                    .maxTokens(maxTokens)
                    .build();
            LOGGER.info("Groq LLM provider initialized with model: {}", model);
        } else {
            this.chatModel = null;
            LOGGER.info("Groq LLM provider is disabled");
        }
    }

    @Override
    public <T> T generateStructuredOutput(String systemPrompt, String userPrompt, Class<T> responseType) {
        if (!enabled || chatModel == null) {
            return null;
        }

        try {
            String response = generateText(systemPrompt, userPrompt);
            if (response == null || response.isBlank()) {
                return null;
            }

            String jsonContent = extractJson(response);
            return objectMapper.readValue(jsonContent, responseType);

        } catch (Exception e) {
            LOGGER.error("Failed to generate structured output for type {}", responseType.getSimpleName(), e);
            return null;
        }
    }

    @Override
    public String generateText(String systemPrompt, String userPrompt) {
        if (!enabled || chatModel == null) {
            LOGGER.debug("Groq LLM provider is disabled, returning null");
            return null;
        }

        // Check if we're paused due to daily rate limit
        if (isDailyRateLimitPaused()) {
            LOGGER.debug("Groq LLM provider is paused due to daily rate limit, skipping request");
            return null;
        }

        try {
            String fullPrompt = systemPrompt + "\n\n" + userPrompt;
            return chatModel.generate(fullPrompt);
        } catch (Exception e) {
            // Check if this is a daily rate limit error
            if (isDailyRateLimitError(e)) {
                handleDailyRateLimitHit();
            } else {
                LOGGER.error("Failed to generate text from Groq: {}", e.getMessage());
            }
            return null;
        }
    }

    /**
     * Check if the provider is currently paused due to daily rate limit.
     * Automatically resets when a new day (UTC) begins.
     */
    @Override
    public boolean isDailyRateLimitPaused() {
        LocalDate pausedDate = dailyLimitHitDate.get();
        if (pausedDate == null) {
            return false;
        }

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        if (today.isAfter(pausedDate)) {
            // New day has started, reset the pause
            dailyLimitHitDate.set(null);
            LOGGER.info("Daily rate limit pause has been reset for new day");
            return false;
        }

        return true;
    }

    /**
     * Check if the exception indicates a daily token rate limit error.
     */
    private boolean isDailyRateLimitError(Exception e) {
        String message = e.getMessage();
        if (message == null) {
            Throwable cause = e.getCause();
            if (cause != null) {
                message = cause.getMessage();
            }
        }
        return message != null && message.toLowerCase().contains(DAILY_RATE_LIMIT_PATTERN);
    }

    /**
     * Handle when daily rate limit is hit - pause requests until next day.
     */
    private void handleDailyRateLimitHit() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        dailyLimitHitDate.set(today);
        LOGGER.warn("Groq daily token rate limit reached. Pausing all LLM requests until {} UTC.",
                today.plusDays(1));
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public String getProviderName() {
        return "Groq";
    }

    private String extractJson(String content) {
        if (content == null) {
            return null;
        }

        int arrayStart = content.indexOf('[');
        int objectStart = content.indexOf('{');

        int start;
        char endChar;

        if (arrayStart >= 0 && (objectStart < 0 || arrayStart < objectStart)) {
            start = arrayStart;
            endChar = ']';
        } else if (objectStart >= 0) {
            start = objectStart;
            endChar = '}';
        } else {
            return content;
        }

        int end = content.lastIndexOf(endChar);
        if (end > start) {
            return content.substring(start, end + 1);
        }

        return content;
    }
}
