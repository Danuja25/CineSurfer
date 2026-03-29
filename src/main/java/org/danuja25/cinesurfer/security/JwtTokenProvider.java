package org.danuja25.cinesurfer.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.WebAuthnProperties;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * JWT Token provider for generating tokens for passkey-authenticated users.
 * Generates tokens compatible with the existing JWT validation setup.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private final WebAuthnProperties webAuthnProperties;

    /**
     * Generate a JWT token for a user authenticated via passkey.
     *
     * @param userId   The user's database ID
     * @param username The user's username
     * @param email    The user's email
     * @param roles    The user's roles
     * @return JWT token string
     */
    public String generateToken(Long userId, String username, String email, List<String> roles) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(webAuthnProperties.getJwt().getExpiration());

        SecretKey key = Keys.hmacShaKeyFor(
                webAuthnProperties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8));

        String token = Jwts.builder()
                .setSubject(userId.toString())
                .claim("preferred_username", username)
                .claim("email", email)
                .claim("realm_access", Map.of("roles", roles))
                .claim("auth_method", "webauthn")
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(expiry))
                .setIssuer(webAuthnProperties.getRpName())
                .signWith(key)
                .compact();

        log.info("Generated JWT token for user: {} via passkey authentication", username);
        return token;
    }

    /**
     * Get token expiration time in seconds.
     */
    public long getExpirationSeconds() {
        return webAuthnProperties.getJwt().getExpiration() / 1000;
    }
}
