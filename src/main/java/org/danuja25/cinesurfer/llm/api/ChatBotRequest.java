package org.danuja25.cinesurfer.llm.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * DTOs for the chatbot API.
 */

public record ChatBotRequest(
        @NotBlank
        @Size(max = 2000, message = "Message must not exceed 2000 characters")
        String message,

        @Valid
        @Size(max = 20, message = "Conversation history must not exceed 20 messages")
        List<ChatMessage> history) {
}
