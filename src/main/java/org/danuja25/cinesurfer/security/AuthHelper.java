package org.danuja25.cinesurfer.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

import static java.util.Objects.isNull;

public class AuthHelper {

    /**
     * Retrieve the current {@link CineSurferSession} from the security context.
     *
     * @return session information or {@code null} if not authenticated
     */
    public static CineSurferSession getSession() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof CineSurferAuthentication cineSurferAuthentication)) {
            return null;
        }
        Object details = cineSurferAuthentication.getDetails();
        if (isNull(details) || !(details instanceof CineSurferSession)) {
            return null;
        }
        return (CineSurferSession) details;
    }

    /**
     * Create a JWT token for the provided user and session details.
     */
    public static String createToken(String userKey, String sessionKey, List<String> userPermissions,
                                    String secret, long expirationMillis) {

        if (isNull(userKey) || isNull(sessionKey) || isNull(userPermissions) || userPermissions.isEmpty()) {
            return null;
        }

        Timestamp expiryTime = getSession() != null ? getSession().expiryTime() : null;
        if (isNull(expiryTime)) {
            throw new SessionAuthenticationException("Session expiry time is not set");
        }

        if (OffsetDateTime.now().toInstant().isAfter(expiryTime.toInstant())) {
            throw new SessionAuthenticationException("Session expired");
        }

        return TokenFactory.generateToken(userKey, secret, expirationMillis);
    }
}

