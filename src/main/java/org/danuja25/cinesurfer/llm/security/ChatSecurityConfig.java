package org.danuja25.cinesurfer.llm.security;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Externalized security configuration for the LLM chat endpoint.
 * All values are tuneable via {@code cinesurfer.chat.security.*} properties.
 */
@Configuration
@ConfigurationProperties(prefix = "cinesurfer.chat.security")
public class ChatSecurityConfig {

    /** Maximum character length of a single user message. */
    private int maxMessageLength = 2000;

    /** Maximum number of history messages allowed per request. */
    private int maxHistorySize = 20;

    /** Maximum character length of each history message's content. */
    private int maxHistoryMessageLength = 4000;

    /** Per-user chat requests allowed per minute. */
    private int rateLimitRequestsPerMinute = 10;

    /** Per-user burst capacity for chat rate limiter. */
    private int rateLimitBurstCapacity = 5;

    /** Maximum character length of an LLM response before truncation. */
    private int maxResponseLength = 10000;

    /** Domains allowed for the WebTools fetchAndExtract tool (empty = all non-internal). */
    private List<String> allowedFetchDomains = List.of();

    /** Whether prompt injection detection should block requests (true) or only log warnings (false). */
    private boolean promptInjectionBlockEnabled = false;

    /** Maximum estimated input tokens (word-count × 1.3 heuristic) before the request is rejected. */
    private int maxInputTokenEstimate = 800;

    /** Whether PII scrubbing (emails, phone numbers, SSNs, credit cards) is enabled. */
    private boolean piiScrubEnabled = true;

    // --- Getters and Setters ---

    public int getMaxMessageLength() {
        return maxMessageLength;
    }

    public void setMaxMessageLength(int maxMessageLength) {
        this.maxMessageLength = maxMessageLength;
    }

    public int getMaxHistorySize() {
        return maxHistorySize;
    }

    public void setMaxHistorySize(int maxHistorySize) {
        this.maxHistorySize = maxHistorySize;
    }

    public int getMaxHistoryMessageLength() {
        return maxHistoryMessageLength;
    }

    public void setMaxHistoryMessageLength(int maxHistoryMessageLength) {
        this.maxHistoryMessageLength = maxHistoryMessageLength;
    }

    public int getRateLimitRequestsPerMinute() {
        return rateLimitRequestsPerMinute;
    }

    public void setRateLimitRequestsPerMinute(int rateLimitRequestsPerMinute) {
        this.rateLimitRequestsPerMinute = rateLimitRequestsPerMinute;
    }

    public int getRateLimitBurstCapacity() {
        return rateLimitBurstCapacity;
    }

    public void setRateLimitBurstCapacity(int rateLimitBurstCapacity) {
        this.rateLimitBurstCapacity = rateLimitBurstCapacity;
    }

    public int getMaxResponseLength() {
        return maxResponseLength;
    }

    public void setMaxResponseLength(int maxResponseLength) {
        this.maxResponseLength = maxResponseLength;
    }

    public List<String> getAllowedFetchDomains() {
        return allowedFetchDomains;
    }

    public void setAllowedFetchDomains(List<String> allowedFetchDomains) {
        this.allowedFetchDomains = allowedFetchDomains;
    }

    public boolean isPromptInjectionBlockEnabled() {
        return promptInjectionBlockEnabled;
    }

    public void setPromptInjectionBlockEnabled(boolean promptInjectionBlockEnabled) {
        this.promptInjectionBlockEnabled = promptInjectionBlockEnabled;
    }

    public int getMaxInputTokenEstimate() {
        return maxInputTokenEstimate;
    }

    public void setMaxInputTokenEstimate(int maxInputTokenEstimate) {
        this.maxInputTokenEstimate = maxInputTokenEstimate;
    }

    public boolean isPiiScrubEnabled() {
        return piiScrubEnabled;
    }

    public void setPiiScrubEnabled(boolean piiScrubEnabled) {
        this.piiScrubEnabled = piiScrubEnabled;
    }
}
