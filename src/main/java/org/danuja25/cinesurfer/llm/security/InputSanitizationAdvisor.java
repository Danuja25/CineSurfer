package org.danuja25.cinesurfer.llm.security;

import java.util.ArrayList;
import java.util.List;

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

/**
 * Spring AI {@link CallAdvisor} that sanitizes user input before it reaches the LLM.
 * <p>
 * Runs first in the advisor chain (order 100). Strips null-bytes, Unicode
 * direction-override characters, and collapses excessive whitespace.
 * Also enforces the configured maximum message length.
 * <p>
 * Part of the LLM Gateway guardrail chain (OWASP LLM01 / LLM10).
 */
@Component
public class InputSanitizationAdvisor implements CallAdvisor {

    private static final Logger LOGGER = LoggerFactory.getLogger(InputSanitizationAdvisor.class);

    private final ChatSecurityConfig config;

    public InputSanitizationAdvisor(ChatSecurityConfig config) {
        this.config = config;
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request, CallAdvisorChain chain) {
        Prompt prompt = request.prompt();
        List<Message> messages = prompt.getInstructions();

        boolean modified = false;
        List<Message> sanitizedMessages = new ArrayList<>(messages.size());

        for (Message message : messages) {
            if (message instanceof UserMessage userMessage) {
                String text = userMessage.getText();
                if (text != null && !text.isEmpty()) {
                    String sanitized = ChatInputSanitizer.sanitizeInput(text);

                    // Enforce max message length
                    if (sanitized.length() > config.getMaxMessageLength()) {
                        LOGGER.warn("User message exceeds max length ({} > {}), truncating",
                                sanitized.length(), config.getMaxMessageLength());
                        sanitized = sanitized.substring(0, config.getMaxMessageLength());
                    }

                    if (!sanitized.equals(text)) {
                        LOGGER.debug("Input sanitized: original length={}, sanitized length={}",
                                text.length(), sanitized.length());
                        sanitizedMessages.add(new UserMessage(sanitized));
                        modified = true;
                        continue;
                    }
                }
            }
            sanitizedMessages.add(message);
        }

        if (modified) {
            Prompt sanitizedPrompt = new Prompt(sanitizedMessages, prompt.getOptions());
            request = request.mutate().prompt(sanitizedPrompt).build();
        }

        return chain.nextCall(request);
    }

    @Override
    public String getName() {
        return "InputSanitizationAdvisor";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}
