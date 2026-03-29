package org.danuja25.cinesurfer.llm.api;

import java.util.List;

/**
 * Chatbot response DTO.
 */
public record ChatBotResponse(
        String answer,
        List<SourceLink> sources) {
}
