package org.danuja25.cinesurfer.llm.security;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link ChatInputSanitizer} covering:
 * - Output sanitization (XSS prevention)
 * - SSRF URL validation
 * - Secure logging truncation
 */
class ChatInputSanitizerTest {

    // =============== Output Sanitization ===============

    @Nested
    class OutputSanitization {

        @Test
        void stripsScriptTags() {
            String input = "Hello <script>alert('xss')</script> world";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.contains("<script>"));
            assertFalse(result.contains("</script>"));
            assertTrue(result.contains("Hello"));
            assertTrue(result.contains("world"));
        }

        @Test
        void stripsScriptTagsCaseInsensitive() {
            String input = "Test <SCRIPT>evil()</SCRIPT> end";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("<script>"));
        }

        @Test
        void stripsJavascriptUri() {
            String input = "Click [here](javascript:alert(1))";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("javascript:"));
        }

        @Test
        void stripsOnEventHandlers() {
            String input = "<div onmouseover=alert(1)>hover</div>";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.contains("onmouseover="));
        }

        @Test
        void preservesCleanContent() {
            String input = "This is a **clean** markdown response about movies.";
            assertEquals(input, ChatInputSanitizer.sanitizeOutput(input));
        }

        @Test
        void handlesNullAndBlank() {
            assertNull(ChatInputSanitizer.sanitizeOutput(null));
            assertEquals("", ChatInputSanitizer.sanitizeOutput(""));
            assertEquals("   ", ChatInputSanitizer.sanitizeOutput("   "));
        }
    }

    // =============== Response Truncation ===============

    @Nested
    class ResponseTruncation {

        @Test
        void truncatesLongResponse() {
            String longResponse = "a".repeat(15000);
            String result = ChatInputSanitizer.truncateResponse(longResponse, 10000);
            assertTrue(result.length() < 15000);
            assertTrue(result.endsWith("[response truncated for safety]"));
        }

        @Test
        void doesNotTruncateShortResponse() {
            String shortResponse = "Short answer about a movie.";
            assertEquals(shortResponse, ChatInputSanitizer.truncateResponse(shortResponse, 10000));
        }

        @Test
        void handlesNull() {
            assertNull(ChatInputSanitizer.truncateResponse(null, 100));
        }
    }

    // =============== SSRF URL Validation ===============

    @Nested
    class SsrfValidation {

        @Test
        void allowsValidHttpsUrl() {
            assertNull(ChatInputSanitizer.validateUrlForFetch(
                    "https://www.imdb.com/title/tt1234567/", List.of()));
        }

        @Test
        void allowsValidHttpUrl() {
            assertNull(ChatInputSanitizer.validateUrlForFetch(
                    "http://example.com/page", List.of()));
        }

        @Test
        void blocksLocalhost() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "http://localhost:8080/admin", List.of()));
        }

        @Test
        void blocksLoopbackIp() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "http://127.0.0.1/secret", List.of()));
        }

        @Test
        void blocksIpv6Loopback() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "http://[::1]/internal", List.of()));
        }

        @Test
        void blocksZeroAddress() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "http://0.0.0.0/", List.of()));
        }

        @Test
        void blocksNonHttpSchemes() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "file:///etc/passwd", List.of()));
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "ftp://internal-server/data", List.of()));
        }

        @Test
        void blocksNullAndEmpty() {
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(null, List.of()));
            assertNotNull(ChatInputSanitizer.validateUrlForFetch("", List.of()));
        }

        @Test
        void enforcesDomainAllowlist() {
            List<String> allowed = List.of("imdb.com", "rottentomatoes.com");

            // Allowed domain
            assertNull(ChatInputSanitizer.validateUrlForFetch(
                    "https://www.imdb.com/title/tt123", allowed));

            // Subdomain of allowed domain
            assertNull(ChatInputSanitizer.validateUrlForFetch(
                    "https://m.imdb.com/title/tt123", allowed));

            // Disallowed domain
            assertNotNull(ChatInputSanitizer.validateUrlForFetch(
                    "https://evil.example.com/attack", allowed));
        }

        @Test
        void emptyAllowlistAllowsAllNonInternal() {
            assertNull(ChatInputSanitizer.validateUrlForFetch(
                    "https://any-external-site.com/page", List.of()));
        }
    }

    // =============== Secure Logging ===============

    @Nested
    class SecureLogging {

        @Test
        void truncatesLongMessage() {
            String longMessage = "a".repeat(200);
            String result = ChatInputSanitizer.truncateForLog(longMessage, 100);
            assertTrue(result.length() < 200);
            assertTrue(result.contains("... [truncated"));
        }

        @Test
        void preservesShortMessage() {
            String shortMessage = "Tell me about Inception";
            assertEquals(shortMessage, ChatInputSanitizer.truncateForLog(shortMessage, 100));
        }

        @Test
        void handlesNull() {
            assertEquals("[null]", ChatInputSanitizer.truncateForLog(null, 100));
        }
    }

    // =============== Input Sanitization ===============

    @Nested
    class InputSanitization {

        @Test
        void stripsNullBytes() {
            String input = "Hello\0World";
            String result = ChatInputSanitizer.sanitizeInput(input);
            assertFalse(result.contains("\0"));
            assertEquals("HelloWorld", result);
        }

        @Test
        void stripsUnicodeDirectionOverrides() {
            String input = "a\u202Ab\u202Bc\u202Cd\u202De\u202E";
            String result = ChatInputSanitizer.sanitizeInput(input);
            assertEquals("abcde", result);
        }

        @Test
        void collapsesExcessiveWhitespace() {
            String input = "Hello    World";
            String result = ChatInputSanitizer.sanitizeInput(input);
            assertEquals("Hello  World", result);
        }

        @Test
        void handlesNull() {
            assertNull(ChatInputSanitizer.sanitizeInput(null));
        }

        @Test
        void handlesEmpty() {
            assertEquals("", ChatInputSanitizer.sanitizeInput(""));
        }
    }

    // =============== Enhanced Output Sanitization ===============

    @Nested
    class EnhancedOutputSanitization {

        @Test
        void stripsIframeTags() {
            String input = "See: <iframe src='evil.com'></iframe>";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("<iframe"));
        }

        @Test
        void stripsObjectTags() {
            String input = "obj: <object data='malware.swf'></object>";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("<object"));
        }

        @Test
        void stripsEmbedTags() {
            String input = "<embed src='evil.swf'>";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("<embed"));
        }

        @Test
        void stripsFormTags() {
            String input = "<form action='evil.com'><input></form>";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("<form"));
        }

        @Test
        void stripsVbscriptUri() {
            String input = "Click [here](vbscript:MsgBox)";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.toLowerCase().contains("vbscript:"));
        }

        @Test
        void stripsDataUri() {
            String input = "![img](data:text/html;base64,PHNjcmlwdD4=)";
            String result = ChatInputSanitizer.sanitizeOutput(input);
            assertFalse(result.contains("base64"));
        }
    }
}
