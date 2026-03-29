package org.danuja25.cinesurfer.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for WebAuthn/Passkey authentication.
 */
@Data
@Component
@ConfigurationProperties(prefix = "webauthn")
public class WebAuthnProperties {

    /**
     * Relying Party ID - typically the domain name (e.g., "example.com").
     * For localhost development, use "localhost".
     */
    private String rpId = "localhost";

    /**
     * Relying Party display name shown to users during registration.
     */
    private String rpName = "CineSurfer";

    /**
     * Allowed origin for WebAuthn ceremonies.
     * Must match the origin of the frontend application.
     */
    private String origin = "http://localhost:4200";

    /**
     * Timeout for WebAuthn ceremonies in milliseconds.
     */
    private long timeout = 60000;

    /**
     * JWT configuration for passkey-authenticated sessions.
     */
    private Jwt jwt = new Jwt();

    @Data
    public static class Jwt {
        /**
         * Secret key for JWT signing (should be at least 256 bits).
         */
        private String secret = "your-256-bit-secret-key-here-change-in-production";

        /**
         * JWT token expiration time in milliseconds (default: 24 hours).
         */
        private long expiration = 86400000;
    }
}
