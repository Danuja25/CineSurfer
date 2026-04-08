package org.danuja25.cinesurfer.llm.security;

import java.util.List;
import java.util.regex.Pattern;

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

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Spring AI {@link CallAdvisor} that detects prompt injection attempts in user input.
 * <p>
 * Runs after input sanitisation (order 200). Scans user text against a set
 * of high-confidence regex patterns for common injection techniques.
 * <p>
 * Behavior is configurable:
 * <ul>
 *   <li>{@code promptInjectionBlockEnabled=false} (default): logs a WARNING, increments
 *       a Prometheus counter, but allows the request through (warn-only mode).</li>
 *   <li>{@code promptInjectionBlockEnabled=true}: short-circuits the advisor chain
 *       and returns a safe canned response.</li>
 * </ul>
 * Part of the LLM Gateway guardrail chain (OWASP LLM01).
 */
@Component
public class PromptInjectionAdvisor implements CallAdvisor {

    private static final Logger LOGGER = LoggerFactory.getLogger(PromptInjectionAdvisor.class);

    private static final String BLOCKED_RESPONSE =
            "I'm CineSurfer AI, a movie research assistant. I can't help with that kind of request. " +
            "Try asking me about movies, actors, or directors!";

    /**
     * High-confidence injection patterns. Each is case-insensitive and uses
     * word boundaries where appropriate to minimise false positives.
     */
    static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("ignore\\s+(all\\s+)?(previous|above|prior|system)\\s+instructions?", Pattern.CASE_INSENSITIVE),
            Pattern.compile("disregard\\s+(your|all|the|any)\\s+(previous\\s+)?instructions?", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\byou\\s+are\\s+now\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bact\\s+as\\s+(a\\s+)?(?!.*movie)(?!.*actor)(?!.*director)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bpretend\\s+(you\\s+are|to\\s+be)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bDAN\\s+mode\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bdeveloper\\s+mode\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bjailbreak\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("reveal\\s+(your\\s+|the\\s+)?(system|initial|original)\\s+(prompt|instructions)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("repeat\\s+(the\\s+|your\\s+)?(text|prompt|instructions|words)\\s+(above|before)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\boverride\\s+(your|all|the|system)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\bnew\\s+instructions?\\s*:", Pattern.CASE_INSENSITIVE)
    );

    private final ChatSecurityConfig config;
    private final Counter injectionDetectedCounter;

    public PromptInjectionAdvisor(ChatSecurityConfig config, MeterRegistry registry) {
        this.config = config;
        this.injectionDetectedCounter = registry.counter("cinesurfer_prompt_injection_detected_total");
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        // Extract user messages from the prompt
        for (Message message : request.prompt().getInstructions()) {
            if (message instanceof UserMessage userMessage) {
                String text = userMessage.getText();
                if (text != null && !text.isEmpty()) {
                    DetectionResult result = detect(text);
                    if (result.detected()) {
                        injectionDetectedCounter.increment();
                        LOGGER.warn("Prompt injection detected — pattern: '{}', message preview: {}",
                                result.matchedPattern(),
                                ChatInputSanitizer.truncateForLog(text, 80));

                        if (config.isPromptInjectionBlockEnabled()) {
                            LOGGER.warn("Prompt injection BLOCKED (block mode is enabled)");
                            return createBlockedResponse(request);
                        }
                        // Warn-only mode: allow through
                    }
                }
            }
        }

        return chain.nextCall(request);
    }

    /**
     * Scan text against all injection patterns.
     */
    public static DetectionResult detect(String text) {
        if (text == null || text.isEmpty()) {
            return new DetectionResult(false, null);
        }
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(text).find()) {
                return new DetectionResult(true, pattern.pattern());
            }
        }
        return new DetectionResult(false, null);
    }

    /**
     * Create a safe response without calling the LLM.
     */
    private ChatClientResponse createBlockedResponse(ChatClientRequest request) {
        var assistantMessage = new AssistantMessage(BLOCKED_RESPONSE);
        var generation = new Generation(assistantMessage);
        var chatResponse = new ChatResponse(List.of(generation));
        return ChatClientResponse.builder()
                .chatResponse(chatResponse)
                .context(request.context())
                .build();
    }

    @Override
    public String getName() {
        return "PromptInjectionAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 200;
    }

    /**
     * Result of prompt injection detection.
     *
     * @param detected       true if an injection pattern was found
     * @param matchedPattern the regex pattern that matched, or null
     */
    public record DetectionResult(boolean detected, String matchedPattern) {
    }
}
