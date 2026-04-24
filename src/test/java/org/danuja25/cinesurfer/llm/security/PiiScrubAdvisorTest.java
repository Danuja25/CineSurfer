package org.danuja25.cinesurfer.llm.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link PiiScrubAdvisor} — verifies that structured PII is
 * correctly detected and masked while movie-domain entities are left untouched.
 */
class PiiScrubAdvisorTest {

    // ---- Email scrubbing ----

    @Test
    @DisplayName("Scrubs email addresses from user message")
    void scrubsEmailAddresses() {
        var result = PiiScrubAdvisor.scrub("Contact me at john.doe@example.com for details");
        assertTrue(result.modified());
        assertEquals("Contact me at [EMAIL_REDACTED] for details", result.scrubbedText());
        assertEquals(1, result.detectionCount());
    }

    @Test
    @DisplayName("Scrubs multiple emails in one message")
    void scrubsMultipleEmails() {
        var result = PiiScrubAdvisor.scrub("Send to alice@test.org and bob@company.co.uk");
        assertTrue(result.modified());
        assertEquals("Send to [EMAIL_REDACTED] and [EMAIL_REDACTED]", result.scrubbedText());
        assertEquals(2, result.detectionCount());
    }

    // ---- SSN scrubbing ----

    @Test
    @DisplayName("Scrubs US Social Security Numbers")
    void scrubsSsn() {
        var result = PiiScrubAdvisor.scrub("My SSN is 123-45-6789");
        assertTrue(result.modified());
        assertEquals("My SSN is [SSN_REDACTED]", result.scrubbedText());
    }

    // ---- Credit card scrubbing ----

    @Test
    @DisplayName("Scrubs credit card numbers with dashes")
    void scrubsCreditCardWithDashes() {
        var result = PiiScrubAdvisor.scrub("Card: 4111-1111-1111-1111");
        assertTrue(result.modified());
        assertFalse(result.scrubbedText().contains("4111"));
    }

    @Test
    @DisplayName("Scrubs credit card numbers with spaces")
    void scrubsCreditCardWithSpaces() {
        var result = PiiScrubAdvisor.scrub("Card: 4111 1111 1111 1111");
        assertTrue(result.modified());
        assertFalse(result.scrubbedText().contains("4111"));
    }

    // ---- Phone number scrubbing ----

    @Test
    @DisplayName("Scrubs US phone number format")
    void scrubsUsPhoneNumber() {
        var result = PiiScrubAdvisor.scrub("Call me at (234) 567-8901");
        assertTrue(result.modified());
        assertEquals("Call me at [PHONE_REDACTED]", result.scrubbedText());
    }

    @Test
    @DisplayName("Scrubs international phone number format")
    void scrubsInternationalPhone() {
        var result = PiiScrubAdvisor.scrub("Reach me at +44 20 7946 0958");
        assertTrue(result.modified());
        assertFalse(result.scrubbedText().contains("7946"));
    }

    // ---- Domain entities NOT scrubbed ----

    @ParameterizedTest
    @DisplayName("Does NOT scrub movie-domain queries")
    @ValueSource(strings = {
            "What's Brad Pitt's newest movie shot in England by Netflix",
            "Show me Christopher Nolan films made in London",
            "List all Marvel movies directed by Ryan Coogler",
            "Find movies starring Scarlett Johansson and Robert Downey Jr",
            "Any good horror movies set in Tokyo?",
            "Warner Bros films from 2024",
            "What did Paramount release last year?"
    })
    void doesNotScrubMovieDomainEntities(String query) {
        var result = PiiScrubAdvisor.scrub(query);
        assertFalse(result.modified(), "Query should NOT be modified: " + query);
        assertEquals(query, result.scrubbedText());
    }

    // ---- Mixed content ----

    @Test
    @DisplayName("Scrubs PII but preserves domain entities in mixed message")
    void scrubsPiiButPreservesDomainEntities() {
        String input = "I'm john@gmail.com, show me Brad Pitt movies. Call me at (555) 123-4567";
        var result = PiiScrubAdvisor.scrub(input);
        assertTrue(result.modified());
        // Email and phone should be redacted
        assertFalse(result.scrubbedText().contains("john@gmail.com"));
        assertFalse(result.scrubbedText().contains("555"));
        // Actor name should be preserved
        assertTrue(result.scrubbedText().contains("Brad Pitt"));
    }

    // ---- Edge cases ----

    @Test
    @DisplayName("Handles null input gracefully")
    void handlesNullInput() {
        var result = PiiScrubAdvisor.scrub(null);
        assertFalse(result.modified());
        assertNull(result.scrubbedText());
    }

    @Test
    @DisplayName("Handles empty input gracefully")
    void handlesEmptyInput() {
        var result = PiiScrubAdvisor.scrub("");
        assertFalse(result.modified());
        assertEquals("", result.scrubbedText());
    }

    @Test
    @DisplayName("No false positives on year numbers")
    void noFalsePositivesOnYears() {
        var result = PiiScrubAdvisor.scrub("Best movies of 2024 and 2025");
        assertFalse(result.modified());
    }

    @Test
    @DisplayName("Detection count and types are accurate")
    void detectionMetadataIsAccurate() {
        var result = PiiScrubAdvisor.scrub("Email: a@b.com, SSN: 111-22-3333");
        assertTrue(result.modified());
        assertEquals(2, result.detectionCount());
        assertTrue(result.detectedTypes().stream().anyMatch(t -> t.startsWith("EMAIL")));
        assertTrue(result.detectedTypes().stream().anyMatch(t -> t.startsWith("SSN")));
    }
}
