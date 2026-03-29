package org.danuja25.cinesurfer.llm.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * A single message in conversation history.
 */
public record ChatMessage(
        @NotBlank
        @Pattern(regexp = "^(user|assistant)$", message = "Role must be 'user' or 'assistant'")
        String role,

        @NotBlank
        @Size(max = 4000, message = "Message content must not exceed 4000 characters")
        String content) {
}
