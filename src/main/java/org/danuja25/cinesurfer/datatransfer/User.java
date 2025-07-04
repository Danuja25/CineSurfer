package org.danuja25.cinesurfer.datatransfer;

import java.time.LocalDateTime;
import java.util.Set;

public record User(String username, String email, String password, Set<Role> roles, boolean accountNonExpired, boolean accountNonLocked, boolean credentialsNonExpired, boolean enabled, int failedLoginAttempts, LocalDateTime lastLoginAttempt, LocalDateTime createdAt, LocalDateTime updatedAt) {
}
