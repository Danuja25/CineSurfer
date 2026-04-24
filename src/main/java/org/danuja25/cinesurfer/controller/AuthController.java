package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

/**
 * Authentication controller for handling Keycloak-based authentication
 */
@RestController
@RequestMapping("/api/auth")
@Validated
@Tag(name = "Auth API", description = "Keycloak-based authentication – login, token refresh, logout, and token validation")
public class AuthController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuthController.class);

    private final WebClient webClient;
    private final String keycloakTokenUrl;
    private final String keycloakClientId;
    private final String keycloakClientSecret;

    public AuthController(
            WebClient.Builder webClientBuilder,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}") String issuerUri,
            @Value("${keycloak.client-id:cinesurfer-client}") String clientId,
            @Value("${keycloak.client-secret:}") String clientSecret) {
        this.webClient = webClientBuilder.build();
        this.keycloakTokenUrl = issuerUri + "/protocol/openid-connect/token";
        this.keycloakClientId = clientId;
        this.keycloakClientSecret = clientSecret;
    }

    @Operation(summary = "Login with credentials", description = "Exchanges username and password for a Keycloak access token and refresh token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Login successful – tokens returned"),
            @ApiResponse(responseCode = "401", description = "Invalid credentials", content = @Content)
    })
    @PostMapping("/login")
    public Mono<ResponseEntity<TokenResponse>> login(@Valid @RequestBody LoginRequest request) {
        LOGGER.info("Login attempt for user: {}", request.getUsername());

        return webClient.post()
                .uri(keycloakTokenUrl)
                .body(BodyInserters.fromFormData("grant_type", "password")
                        .with("client_id", keycloakClientId)
                        .with("client_secret", keycloakClientSecret)
                        .with("username", request.getUsername())
                        .with("password", request.getPassword())
                        .with("scope", "openid profile email"))
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        response -> response.bodyToMono(String.class)
                                .flatMap(body -> {
                                    LOGGER.error("Keycloak authentication failed: {}", body);
                                    return Mono.error(new AuthenticationException("Invalid credentials"));
                                }))
                .bodyToMono(KeycloakTokenResponse.class)
                .map(keycloakResponse -> {
                    TokenResponse response = new TokenResponse(
                            keycloakResponse.getAccess_token(),
                            keycloakResponse.getRefresh_token(),
                            "Bearer",
                            keycloakResponse.getExpires_in(),
                            keycloakResponse.getRefresh_expires_in()
                    );
                    LOGGER.info("User {} logged in successfully", request.getUsername());
                    return ResponseEntity.ok(response);
                })
                .onErrorResume(AuthenticationException.class, e -> {
                    LOGGER.warn("Authentication failed for user: {}", request.getUsername());
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(new TokenResponse(null, null, null, null, null)));
                });
    }

    @Operation(summary = "Refresh access token", description = "Exchanges a refresh token for a new access token.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token refreshed successfully"),
            @ApiResponse(responseCode = "401", description = "Invalid refresh token", content = @Content)
    })
    @PostMapping("/refresh")
    public Mono<ResponseEntity<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        LOGGER.info("Token refresh attempt");

        return webClient.post()
                .uri(keycloakTokenUrl)
                .body(BodyInserters.fromFormData("grant_type", "refresh_token")
                        .with("client_id", keycloakClientId)
                        .with("client_secret", keycloakClientSecret)
                        .with("refresh_token", request.getRefreshToken()))
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(),
                        response -> response.bodyToMono(String.class)
                                .flatMap(body -> {
                                    LOGGER.error("Token refresh failed: {}", body);
                                    return Mono.error(new AuthenticationException("Invalid refresh token"));
                                }))
                .bodyToMono(KeycloakTokenResponse.class)
                .map(keycloakResponse -> {
                    TokenResponse response = new TokenResponse(
                            keycloakResponse.getAccess_token(),
                            keycloakResponse.getRefresh_token(),
                            "Bearer",
                            keycloakResponse.getExpires_in(),
                            keycloakResponse.getRefresh_expires_in()
                    );
                    LOGGER.info("Token refreshed successfully");
                    return ResponseEntity.ok(response);
                })
                .onErrorResume(AuthenticationException.class, e -> {
                    LOGGER.warn("Token refresh failed");
                    return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(new TokenResponse(null, null, null, null, null)));
                });
    }

    @Operation(summary = "Logout", description = "Invalidates the refresh token at Keycloak (best-effort).")
    @ApiResponse(responseCode = "200", description = "Logged out successfully")
    @PostMapping("/logout")
    public Mono<ResponseEntity<Map<String, String>>> logout(@Valid @RequestBody LogoutRequest request) {
        LOGGER.info("Logout attempt");

        String logoutUrl = keycloakTokenUrl.replace("/token", "/logout");

        return webClient.post()
                .uri(logoutUrl)
                .body(BodyInserters.fromFormData("client_id", keycloakClientId)
                        .with("client_secret", keycloakClientSecret)
                        .with("refresh_token", request.getRefreshToken()))
                .retrieve()
                .bodyToMono(String.class)
                .map(response -> {
                    LOGGER.info("User logged out successfully");
                    return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
                })
                .onErrorResume(e -> {
                    LOGGER.error("Logout failed", e);
                    return Mono.just(ResponseEntity.ok(Map.of("message", "Logged out (best effort)")));
                });
    }

    @Operation(summary = "Validate current token", description = "Validates the current JWT and returns user claims (username, email, roles, expiry).")
    @SecurityRequirement(name = "bearerAuth")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Token is valid – user info returned"),
            @ApiResponse(responseCode = "401", description = "No valid token", content = @Content)
    })
    @GetMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("valid", false, "message", "No valid token"));
        }

        return ResponseEntity.ok(Map.of(
                "valid", true,
                "username", jwt.getClaimAsString("preferred_username"),
                "email", jwt.getClaimAsString("email"),
                "expiresAt", jwt.getExpiresAt(),
                "roles", extractRoles(jwt)
        ));
    }

    private List<String> extractRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null && realmAccess.containsKey("roles")) {
            return (List<String>) realmAccess.get("roles");
        }
        return List.of();
    }

    // DTOs
    @Data
    public static class LoginRequest {
        @NotBlank(message = "Username is required")
        private String username;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    public static class RefreshRequest {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Data
    public static class LogoutRequest {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Data
    public static class TokenResponse {
        private final String accessToken;
        private final String refreshToken;
        private final String tokenType;
        private final Integer expiresIn;
        private final Integer refreshExpiresIn;
    }

    @Data
    private static class KeycloakTokenResponse {
        private String access_token;
        private String refresh_token;
        private String token_type;
        private Integer expires_in;
        private Integer refresh_expires_in;
        private String scope;
    }

    public static class AuthenticationException extends RuntimeException {
        public AuthenticationException(String message) {
            super(message);
        }
    }
}