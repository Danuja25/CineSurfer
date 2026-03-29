package org.danuja25.cinesurfer.llm.api;

/**
 * A source link returned alongside a chatbot answer.
 */
public record SourceLink(
        String title,
        String url) {
}
