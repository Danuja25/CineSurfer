package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.dataaccess.model.passkey.PasskeyCredentialEntity;
import org.danuja25.cinesurfer.security.JwtTokenProvider;
import org.danuja25.cinesurfer.service.WebAuthnService;
import org.danuja25.cinesurfer.service.WebAuthnService.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for WebAuthn/Passkey authentication endpoints.
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/webauthn")
@RequiredArgsConstructor
@Validated
@Tag(name = "WebAuthn (Passkeys)", description = "Passkey registration, passwordless authentication, and credential management")
public class WebAuthnController {

    private final WebAuthnService webAuthnService;
    private final JwtTokenProvider jwtTokenProvider;

    // ==================== Registration Endpoints ====================

    /**
     * Generate registration options for the authenticated user.
     * Requires existing JWT authentication (from Keycloak).
     */
    @Operation(summary = "Get registration options",
            description = "Generate WebAuthn registration options for the authenticated user. Requires an existing JWT from Keycloak.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registration options generated (contains challenge)"),
            @ApiResponse(responseCode = "401", description = "Not authenticated", content = @Content)
    })
    @PostMapping("/register/options")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<RegistrationOptionsResponse> getRegistrationOptions(
            Authentication authentication,
            @RequestBody(required = false) RegistrationOptionsRequest request) {

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long userId = getUserIdFromJwt(jwt);
        String username = jwt.getClaimAsString("preferred_username");
        String displayName = request != null && request.getDisplayName() != null
                ? request.getDisplayName()
                : username;

        RegistrationOptionsResponse options = webAuthnService.generateRegistrationOptions(
                userId, username, displayName);

        return ResponseEntity.ok(options);
    }

    /**
     * Verify and complete passkey registration.
     */
    @Operation(summary = "Verify registration",
            description = "Verify the WebAuthn attestation response and complete passkey registration.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Passkey registered successfully"),
            @ApiResponse(responseCode = "400", description = "Verification failed", content = @Content),
            @ApiResponse(responseCode = "401", description = "Not authenticated", content = @Content)
    })
    @PostMapping("/register/verify")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> verifyRegistration(
            Authentication authentication,
            @Valid @RequestBody RegistrationVerifyRequest request) {

        if (!(authentication.getPrincipal() instanceof Jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            PasskeyCredentialEntity credential = webAuthnService.verifyRegistration(
                    request.getChallenge(),
                    request.getCredentialId(),
                    request.getAttestationObject(),
                    request.getClientDataJSON(),
                    request.getDisplayName(),
                    request.getTransports());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "credentialId", credential.getId(),
                    "message", "Passkey registered successfully"));

        } catch (IllegalArgumentException e) {
            log.warn("Registration verification failed: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()));
        }
    }

    // ==================== Authentication Endpoints ====================

    /**
     * Generate authentication options for passkey login.
     * Does not require existing authentication.
     */
    @Operation(summary = "Get authentication options",
            description = "Generate WebAuthn authentication options for passkey login. No authentication required.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication options generated (contains challenge)")
    })
    @PostMapping("/authenticate/options")
    public ResponseEntity<AuthenticationOptionsResponse> getAuthenticationOptions(
            @RequestBody(required = false) AuthenticationOptionsRequest request) {

        String username = request != null ? request.getUsername() : null;
        AuthenticationOptionsResponse options = webAuthnService.generateAuthenticationOptions(username);

        return ResponseEntity.ok(options);
    }

    /**
     * Verify passkey authentication and return JWT token.
     */
    @Operation(summary = "Verify authentication",
            description = "Verify the WebAuthn assertion response and return a JWT access token for the authenticated user.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Authentication successful – JWT token returned"),
            @ApiResponse(responseCode = "401", description = "Verification failed", content = @Content)
    })
    @PostMapping("/authenticate/verify")
    public ResponseEntity<Map<String, Object>> verifyAuthentication(
            @Valid @RequestBody AuthenticationVerifyRequest request) {

        try {
            AuthenticationResult result = webAuthnService.verifyAuthentication(
                    request.getChallenge(),
                    request.getCredentialId(),
                    request.getAuthenticatorData(),
                    request.getClientDataJSON(),
                    request.getSignature(),
                    request.getUserHandle());

            // Generate JWT token for the authenticated user
            String token = jwtTokenProvider.generateToken(
                    result.userId(),
                    result.username(),
                    result.email(),
                    result.roles());

            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "accessToken", token,
                    "tokenType", "Bearer",
                    "expiresIn", jwtTokenProvider.getExpirationSeconds(),
                    "username", result.username()));

        } catch (IllegalArgumentException e) {
            log.warn("Authentication verification failed: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                    "success", false,
                    "error", e.getMessage()));
        }
    }

    // ==================== Credential Management Endpoints ====================

    /**
     * List all passkeys for the authenticated user.
     */
    @Operation(summary = "List passkeys", description = "Returns all registered passkeys for the authenticated user.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "List of passkeys"),
            @ApiResponse(responseCode = "401", description = "Not authenticated", content = @Content)
    })
    @GetMapping("/credentials")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<List<PasskeyInfo>> listCredentials(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Long userId = getUserIdFromJwt(jwt);
        List<PasskeyInfo> passkeys = webAuthnService.getUserPasskeys(userId);
        return ResponseEntity.ok(passkeys);
    }

    /**
     * Delete a passkey.
     */
    @Operation(summary = "Delete a passkey", description = "Deletes a specific passkey by ID. The passkey must belong to the authenticated user.")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Passkey deleted successfully"),
            @ApiResponse(responseCode = "400", description = "Passkey not found or does not belong to user", content = @Content),
            @ApiResponse(responseCode = "401", description = "Not authenticated", content = @Content)
    })
    @DeleteMapping("/credentials/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, Object>> deleteCredential(
            Authentication authentication,
            @Parameter(description = "Passkey credential ID", example = "1")
            @PathVariable Long id) {

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            Long userId = getUserIdFromJwt(jwt);
            webAuthnService.deletePasskey(userId, id);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "message", "Passkey deleted successfully"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "error", e.getMessage()));
        }
    }

    // ==================== Helper Methods ====================

    private Long getUserIdFromJwt(Jwt jwt) {
        // Try to get user ID from 'sub' claim (works for both Keycloak and our tokens)
        String subject = jwt.getSubject();
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException e) {
            // If subject is Keycloak UUID, we need to look up user by keycloak ID
            // This will be handled by the caller
            throw new IllegalStateException(
                    "User ID lookup by Keycloak ID not implemented. Subject: " + subject);
        }
    }

    // ==================== Request DTOs ====================

    @Data
    public static class RegistrationOptionsRequest {
        private String displayName;
    }

    @Data
    public static class RegistrationVerifyRequest {
        @NotBlank(message = "Challenge is required")
        private String challenge;

        @NotBlank(message = "Credential ID is required")
        private String credentialId;

        @NotBlank(message = "Attestation object is required")
        private String attestationObject;

        @NotBlank(message = "Client data JSON is required")
        private String clientDataJSON;

        private String displayName;
        private List<String> transports;
    }

    @Data
    public static class AuthenticationOptionsRequest {
        private String username;
    }

    @Data
    public static class AuthenticationVerifyRequest {
        @NotBlank(message = "Challenge is required")
        private String challenge;

        @NotBlank(message = "Credential ID is required")
        private String credentialId;

        @NotBlank(message = "Authenticator data is required")
        private String authenticatorData;

        @NotBlank(message = "Client data JSON is required")
        private String clientDataJSON;

        @NotBlank(message = "Signature is required")
        private String signature;

        private String userHandle;
    }
}
