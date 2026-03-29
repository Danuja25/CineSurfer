package org.danuja25.cinesurfer.llm.provider;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

/**
 * No-operation LLM provider that serves as a fallback when no LLM is
 * configured.
 * Returns null/empty responses for all operations.
 */
@Component
@ConditionalOnMissingBean(value = LlmProvider.class, ignored = NoOpLlmProvider.class)
public class NoOpLlmProvider implements LlmProvider {

    private static final Logger LOGGER = LoggerFactory.getLogger(NoOpLlmProvider.class);

    public NoOpLlmProvider() {
        LOGGER.info("No LLM provider configured. AI-powered features will be disabled.");
    }

    @Override
    public <T> T generateStructuredOutput(String systemPrompt, String userPrompt, Class<T> responseType) {
        LOGGER.debug("NoOpLlmProvider: generateStructuredOutput called but no LLM configured");
        return null;
    }

    @Override
    public String generateText(String systemPrompt, String userPrompt) {
        LOGGER.debug("NoOpLlmProvider: generateText called but no LLM configured");
        return null;
    }

    @Override
    public boolean isEnabled() {
        return false;
    }

    @Override
    public String getProviderName() {
        return "NoOp";
    }

    @Override
    public boolean isDailyRateLimitPaused() {
        return false;
    }
}
