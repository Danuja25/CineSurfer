package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.handler.UserHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserService.class);

    private final UserHandler userHandler;

    @Autowired
    public UserService(UserHandler userHandler) {
        this.userHandler = userHandler;
    }

    public User createOrUpdateUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalArgumentException("Authentication cannot be null");
        }

        if (!(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new IllegalArgumentException("Invalid authentication type. Expected JWT.");
        }

        try {
            String keycloakId = jwt.getSubject(); // 'sub' claim contains Keycloak user ID
            String username = jwt.getClaimAsString("preferred_username");
            String email = jwt.getClaimAsString("email");
            String firstName = jwt.getClaimAsString("given_name");
            String lastName = jwt.getClaimAsString("family_name");

            // Extract roles from Spring Security authorities
            List<String> roles = authentication.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            LOGGER.info("Processing user login: username={}, keycloakId={}, roles={}",
                    username, keycloakId, roles);

            return userHandler.createOrUpdateUser(
                    keycloakId,
                    username,
                    email,
                    firstName,
                    lastName,
                    roles
            );

        } catch (Exception e) {
            LOGGER.error("Error creating/updating user from JWT", e);
            throw new RuntimeException("Failed to process user authentication", e);
        }
    }

    public User getCurrentUser(String keycloakId, List<String> roles) {
        return userHandler.getUserByKeycloakId(keycloakId, roles)
                .orElseThrow(() -> new RuntimeException("User not found: " + keycloakId));
    }
}