package org.danuja25.cinesurfer.llm.security;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Spring AI {@link CallAdvisor} that scrubs structured PII from user messages
 * before they reach the LLM.
 * <p>
 * Runs after input sanitisation and before prompt injection detection (order 150).
 * Detects and masks:
 * <ul>
 *   <li>Email addresses</li>
 *   <li>Phone numbers (international and US/UK formats)</li>
 *   <li>Social Security Numbers (US SSN format)</li>
 *   <li>Credit/debit card numbers</li>
 *   <li>IBAN numbers</li>
 * </ul>
 * <p>
 * <strong>Design decision:</strong> Person names, locations, and organisations are
 * intentionally NOT scrubbed because they are core domain entities for a movie
 * recommendation assistant (actor names, filming locations, studios).
 * <p>
 * Behavior is configurable via {@code cinesurfer.chat.security.pii-scrub-enabled}:
 * <ul>
 *   <li>{@code true} (default): replaces detected PII with placeholder tokens.</li>
 *   <li>{@code false}: disables PII scrubbing entirely.</li>
 * </ul>
 * Part of the LLM Gateway guardrail chain (OWASP LLM06 — Sensitive Information Disclosure).
 */
@Component
public class PiiScrubAdvisor implements CallAdvisor {

    private static final Logger LOGGER = LoggerFactory.getLogger(PiiScrubAdvisor.class);

    /**
     * PII pattern definitions — each entry pairs a compiled regex with the
     * replacement placeholder that will be substituted into the user message.
     */
    static final List<PiiPattern> PII_PATTERNS = List.of(
            // Email addresses: user@domain.tld
            new PiiPattern(
                    "EMAIL",
                    Pattern.compile("\\b[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}\\b"),
                    "[EMAIL_REDACTED]"
            ),
            // US Social Security Number: 123-45-6789
            new PiiPattern(
                    "SSN",
                    Pattern.compile("\\b\\d{3}-\\d{2}-\\d{4}\\b"),
                    "[SSN_REDACTED]"
            ),
            // Credit/debit card numbers: 1234-5678-9012-3456 or 1234567890123456
            // Supports 13–19 digit card numbers with optional separators
            new PiiPattern(
                    "CREDIT_CARD",
                    Pattern.compile("\\b\\d{4}[\\-\\s]?\\d{4}[\\-\\s]?\\d{4}[\\-\\s]?\\d{1,7}\\b"),
                    "[CARD_REDACTED]"
            ),
            // IBAN: 2 letters + 2 digits + up to 30 alphanumeric (with optional spaces)
            new PiiPattern(
                    "IBAN",
                    Pattern.compile("\\b[A-Z]{2}\\d{2}[\\s]?[A-Z0-9]{4}[\\s]?(?:[A-Z0-9]{4}[\\s]?){1,7}[A-Z0-9]{1,4}\\b"),
                    "[IBAN_REDACTED]"
            ),
            // Phone numbers — international format: +1-234-567-8901, +44 20 7946 0958
            // Also matches common US/UK formats: (234) 567-8901, 234.567.8901
            new PiiPattern(
                    "PHONE",
                    Pattern.compile(
                            "(?:\\+?\\d{1,3}[\\-\\.\\s]?)?" +          // optional country code
                            "\\(?\\d{2,4}\\)?[\\-\\.\\s]?" +           // area code
                            "\\d{3,4}[\\-\\.\\s]?" +                   // first group
                            "\\d{4}\\b"                                 // last four digits
                    ),
                    "[PHONE_REDACTED]"
            )
    );

    private final ChatSecurityConfig config;
    private final Counter piiDetectedCounter;

    public PiiScrubAdvisor(ChatSecurityConfig config, MeterRegistry registry) {
        this.config = config;
        this.piiDetectedCounter = registry.counter("cinesurfer_pii_detected_total");
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        if (!config.isPiiScrubEnabled()) {
            return chain.nextCall(request);
        }

        Prompt prompt = request.prompt();
        List<Message> messages = prompt.getInstructions();

        boolean modified = false;
        List<Message> scrubbedMessages = new ArrayList<>(messages.size());

        for (Message message : messages) {
            if (message instanceof UserMessage userMessage) {
                String text = userMessage.getText();
                if (text != null && !text.isEmpty()) {
                    ScrubResult result = scrub(text);
                    if (result.modified()) {
                        piiDetectedCounter.increment(result.detectionCount());
                        LOGGER.warn("PII scrubbed from user message: {} item(s) redacted (types: {})",
                                result.detectionCount(), result.detectedTypes());
                        scrubbedMessages.add(new UserMessage(result.scrubbedText()));
                        modified = true;
                        continue;
                    }
                }
            }
            scrubbedMessages.add(message);
        }

        if (modified) {
            Prompt scrubbedPrompt = new Prompt(scrubbedMessages, prompt.getOptions());
            request = request.mutate().prompt(scrubbedPrompt).build();
        }

        return chain.nextCall(request);
    }

    /**
     * Scan text for structured PII patterns and replace matches with placeholders.
     *
     * @param text the user input text
     * @return a {@link ScrubResult} containing the scrubbed text and detection metadata
     */
    public static ScrubResult scrub(String text) {
        if (text == null || text.isEmpty()) {
            return new ScrubResult(text, false, 0, List.of());
        }

        String result = text;
        int totalDetections = 0;
        List<String> types = new ArrayList<>();

        for (PiiPattern piiPattern : PII_PATTERNS) {
            var matcher = piiPattern.pattern().matcher(result);
            int count = 0;
            while (matcher.find()) {
                count++;
            }
            if (count > 0) {
                result = piiPattern.pattern().matcher(result).replaceAll(piiPattern.replacement());
                totalDetections += count;
                types.add(piiPattern.name() + "(" + count + ")");
            }
        }

        return new ScrubResult(result, totalDetections > 0, totalDetections, types);
    }

    @Override
    public String getName() {
        return "PiiScrubAdvisor";
    }

    @Override
    public int getOrder() {
        // After InputSanitizationAdvisor (100), before PromptInjectionAdvisor (200)
        return Ordered.HIGHEST_PRECEDENCE + 150;
    }

    /**
     * A named PII detection pattern with its replacement placeholder.
     *
     * @param name        human-readable name for logging (e.g. "EMAIL", "SSN")
     * @param pattern     compiled regex pattern
     * @param replacement placeholder text to substitute (e.g. "[EMAIL_REDACTED]")
     */
    record PiiPattern(String name, Pattern pattern, String replacement) {
    }

    /**
     * Result of PII scrubbing.
     *
     * @param scrubbedText   the text with PII replaced by placeholders
     * @param modified       true if any PII was detected and scrubbed
     * @param detectionCount total number of PII items found
     * @param detectedTypes  list of PII types found with counts (e.g. ["EMAIL(2)", "PHONE(1)"])
     */
    public record ScrubResult(String scrubbedText, boolean modified, int detectionCount, List<String> detectedTypes) {
    }
}
