package org.danuja25.cinesurfer.llm.security;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * Spring AI {@link CallAdvisor} that estimates input token count and rejects messages
 * that are likely to exceed the model's context budget.
 * <p>
 * Uses a simple word-count × 1.3 heuristic (average English tokens per word).
 * This avoids needing model-specific tokenizers while providing a reasonable guard.
 * <p>
 * Runs after prompt injection check (order 300).
 * Part of the LLM Gateway guardrail chain (OWASP LLM10).
 */
@Component
public class TokenBudgetAdvisor implements CallAdvisor {

    private static final Logger LOGGER = LoggerFactory.getLogger(TokenBudgetAdvisor.class);

    /** Approximate tokens-per-word ratio for English text. */
    private static final double TOKENS_PER_WORD = 1.3;

    private static final String BUDGET_EXCEEDED_RESPONSE =
            "Your message is too long for me to process effectively. " +
            "Please try shortening it or breaking it into smaller questions.";

    private final ChatSecurityConfig config;

    public TokenBudgetAdvisor(ChatSecurityConfig config) {
        this.config = config;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        // Estimate tokens from user messages only
        for (Message message : request.prompt().getInstructions()) {
            if (message instanceof UserMessage userMessage) {
                String text = userMessage.getText();
                if (text != null && !text.isEmpty()) {
                    int estimatedTokens = estimateTokens(text);
                    LOGGER.debug("Estimated input tokens: {} (max: {})",
                            estimatedTokens, config.getMaxInputTokenEstimate());

                    if (estimatedTokens > config.getMaxInputTokenEstimate()) {
                        LOGGER.warn("Token budget exceeded: estimated {} tokens > max {} — rejecting request",
                                estimatedTokens, config.getMaxInputTokenEstimate());
                        return createBudgetExceededResponse(request);
                    }
                }
            }
        }

        return chain.nextCall(request);
    }

    /**
     * Estimate token count from text using word-count heuristic.
     */
    static int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        String[] words = text.trim().split("\\s+");
        return (int) Math.ceil(words.length * TOKENS_PER_WORD);
    }

    private ChatClientResponse createBudgetExceededResponse(ChatClientRequest request) {
        var assistantMessage = new AssistantMessage(BUDGET_EXCEEDED_RESPONSE);
        var generation = new Generation(assistantMessage);
        var chatResponse = new ChatResponse(List.of(generation));
        return ChatClientResponse.builder()
                .chatResponse(chatResponse)
                .context(request.context())
                .build();
    }

    @Override
    public String getName() {
        return "TokenBudgetAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 300;
    }
}
