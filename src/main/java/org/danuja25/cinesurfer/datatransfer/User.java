package org.danuja25.cinesurfer.datatransfer;

import java.time.LocalDateTime;
import java.util.List;

public record User(
        Long id,
        String keycloakId,
        String username,
        String email,
        String firstName,
        String lastName,
        boolean enabled,
        List<String> roles,  // Roles from Keycloak JWT
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime lastLogin
) {
}