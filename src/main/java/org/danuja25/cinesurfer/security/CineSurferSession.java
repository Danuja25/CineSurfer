package org.danuja25.cinesurfer.security;

import java.sql.Timestamp;
import java.util.List;

public record CineSurferSession(String userKey, String sessionKey,
                                List<String> userPermissions, Timestamp expiryTime, Timestamp logoutTime) implements SessionInfo {
}
