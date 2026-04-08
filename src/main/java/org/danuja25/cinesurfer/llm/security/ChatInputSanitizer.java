package org.danuja25.cinesurfer.llm.security;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Utility class for sanitizing chat inputs and outputs, and validating URLs
 * to prevent SSRF, XSS, and prompt injection attacks.
 */
public final class ChatInputSanitizer {

    private ChatInputSanitizer() {
    }

    // --- Output Sanitization ---

    private static final Pattern SCRIPT_TAG = Pattern.compile(
            "<\\s*/?\\s*script[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern IFRAME_TAG = Pattern.compile(
            "<\\s*/?\\s*iframe[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern OBJECT_TAG = Pattern.compile(
            "<\\s*/?\\s*object[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern EMBED_TAG = Pattern.compile(
            "<\\s*/?\\s*embed[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern FORM_TAG = Pattern.compile(
            "<\\s*/?\\s*form[^>]*>", Pattern.CASE_INSENSITIVE);
    private static final Pattern JAVASCRIPT_URI = Pattern.compile(
            "javascript\\s*:", Pattern.CASE_INSENSITIVE);
    private static final Pattern VBSCRIPT_URI = Pattern.compile(
            "vbscript\\s*:", Pattern.CASE_INSENSITIVE);
    private static final Pattern DATA_URI = Pattern.compile(
            "data\\s*:[^,]*;base64", Pattern.CASE_INSENSITIVE);
    private static final Pattern ON_EVENT_HANDLER = Pattern.compile(
            "\\bon\\w+\\s*=", Pattern.CASE_INSENSITIVE);

    /**
     * Sanitize LLM output to remove potential XSS vectors.
     * Strips {@code <script>} tags, {@code javascript:} URIs, and inline event handlers.
     */
    public static String sanitizeOutput(String response) {
        if (response == null || response.isBlank()) {
            return response;
        }
        String sanitized = SCRIPT_TAG.matcher(response).replaceAll("");
        sanitized = IFRAME_TAG.matcher(sanitized).replaceAll("");
        sanitized = OBJECT_TAG.matcher(sanitized).replaceAll("");
        sanitized = EMBED_TAG.matcher(sanitized).replaceAll("");
        sanitized = FORM_TAG.matcher(sanitized).replaceAll("");
        sanitized = JAVASCRIPT_URI.matcher(sanitized).replaceAll("");
        sanitized = VBSCRIPT_URI.matcher(sanitized).replaceAll("");
        sanitized = DATA_URI.matcher(sanitized).replaceAll("");
        sanitized = ON_EVENT_HANDLER.matcher(sanitized).replaceAll("");
        return sanitized;
    }

    /**
     * Truncate a response to the maximum allowed length.
     */
    public static String truncateResponse(String response, int maxLength) {
        if (response == null || response.length() <= maxLength) {
            return response;
        }
        return response.substring(0, maxLength) + "\n... [response truncated for safety]";
    }

    // --- Input Sanitization ---

    /** Unicode direction-override characters that can be used for visual text manipulation attacks. */
    private static final Pattern UNICODE_DIRECTION_OVERRIDES = Pattern.compile(
            "[\u202A-\u202E\u2066-\u2069]");
    /** Collapse 3+ consecutive whitespace characters into 2. */
    private static final Pattern EXCESSIVE_WHITESPACE = Pattern.compile(
            "(\\s)\\1{2,}");

    /**
     * Sanitize user input before it reaches the LLM.
     * Strips null-bytes, Unicode direction-override characters,
     * and collapses excessive whitespace.
     */
    public static String sanitizeInput(String message) {
        if (message == null || message.isEmpty()) {
            return message;
        }
        // Strip null bytes
        String sanitized = message.replace("\0", "");
        // Remove unicode direction-override characters
        sanitized = UNICODE_DIRECTION_OVERRIDES.matcher(sanitized).replaceAll("");
        // Collapse excessive whitespace
        sanitized = EXCESSIVE_WHITESPACE.matcher(sanitized).replaceAll("$1$1");
        return sanitized;
    }

    // --- SSRF Protection ---

    /**
     * Validate a URL for safety before making a server-side request.
     * Blocks private/internal IPs, non-HTTP schemes, and optionally
     * enforces a domain allowlist.
     *
     * @param url            the URL to validate
     * @param allowedDomains optional domain allowlist (empty = allow all non-internal)
     * @return null if valid, or an error message describing why the URL was rejected
     */
    public static String validateUrlForFetch(String url, List<String> allowedDomains) {
        if (url == null || url.isBlank()) {
            return "URL is empty";
        }

        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            return "Invalid URL format";
        }

        // Scheme check
        String scheme = uri.getScheme();
        if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            return "Only http and https URLs are allowed";
        }

        // Host check
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            return "URL has no host";
        }

        // Block localhost variants
        if (host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1") || host.equals("::1")
                || host.equals("[::1]") || host.equals("0.0.0.0")) {
            return "Requests to localhost are not allowed";
        }

        // Block private/internal IPs
        try {
            InetAddress addr = InetAddress.getByName(host);
            if (addr.isLoopbackAddress() || addr.isSiteLocalAddress()
                    || addr.isLinkLocalAddress() || addr.isAnyLocalAddress()) {
                return "Requests to internal/private network addresses are not allowed";
            }
        } catch (UnknownHostException e) {
            // If DNS resolution fails, allow it through — it will fail naturally at fetch time
        }

        // Domain allowlist (if configured)
        if (allowedDomains != null && !allowedDomains.isEmpty()) {
            boolean domainAllowed = allowedDomains.stream()
                    .anyMatch(d -> host.equalsIgnoreCase(d) || host.endsWith("." + d));
            if (!domainAllowed) {
                return "Domain '" + host + "' is not in the allowed domains list";
            }
        }

        return null; // URL is safe
    }

    // --- Secure Logging ---

    /**
     * Truncate a message for safe logging (avoids leaking full user prompts).
     */
    public static String truncateForLog(String message, int maxLength) {
        if (message == null) {
            return "[null]";
        }
        if (message.length() <= maxLength) {
            return message;
        }
        return message.substring(0, maxLength) + "... [truncated, total " + message.length() + " chars]";
    }
}
