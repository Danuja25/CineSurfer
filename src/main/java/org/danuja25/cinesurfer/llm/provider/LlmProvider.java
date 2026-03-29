package org.danuja25.cinesurfer.llm.provider;

public interface LlmProvider {

    /**
     * Generate structured output from the LLM that can be parsed into the specified
     * type.
     *
     * @param systemPrompt The system prompt providing context and instructions
     * @param userPrompt   The user prompt with the specific request
     * @param responseType The class type to parse the response into
     * @param <T>          The response type
     * @return The parsed response, or null if generation failed
     */
    <T> T generateStructuredOutput(String systemPrompt, String userPrompt, Class<T> responseType);

    /**
     * Generate plain text output from the LLM.
     *
     * @param systemPrompt The system prompt providing context and instructions
     * @param userPrompt   The user prompt with the specific request
     * @return The generated text, or null if generation failed
     */
    String generateText(String systemPrompt, String userPrompt);

    /**
     * Check if this LLM provider is enabled and ready to use.
     *
     * @return true if the provider is enabled and configured
     */
    boolean isEnabled();

    /**
     * Get the name of this LLM provider for logging/identification.
     *
     * @return The provider name (e.g., "Groq", "OpenAI")
     */
    String getProviderName();

    /**
     * Check if the provider is currently paused due to daily rate limit.
     * When this returns true, callers should skip making any LLM requests
     * entirely until the rate limit period ends.
     *
     * @return true if the provider is paused due to daily rate limit
     */
    boolean isDailyRateLimitPaused();
}
