package org.danuja25.cinesurfer.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.web.authentication.session.SessionAuthenticationException;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;

import static java.util.Objects.isNull;

public class AuthHelper {

//    public static CineSurferSession getSession() {
//        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
//        if (!(authentication instanceof CineSurferAuthentication cineSurferAuthentication)) {
//            return null;
//        }
//        Object details = cineSurferAuthentication.getDetails();
//        if (isNull(details) || !(details instanceof CineSurferSession)) {
//            return null;
//        }
//        return (CineSurferSession)details;
//    }
//
//    private String createToken(String userKey, String sessionKey, List<String> userPermissions) {
//
//        if(isNull(userKey) || isNull(sessionKey) || isNull(userPermissions) || userPermissions.isEmpty()) {
//            return null;
//        }
//
//        Timestamp expiryTime = getSession().expiryTime();
//        if(isNull(expiryTime)) {
//            throw new SessionAuthenticationException("Session expiry time is not set");
//        }
//
//        if(OffsetDateTime.now().toInstant().isBefore(expiryTime.toInstant())) {
//            throw new SessionAuthenticationException("Session expired");
//        }
//
//        return Jwts.builder()
//                .setSubject(userKey)
//                .claim("sessionKey", sessionKey)
//                .claim("permissions", userPermissions)
//                .signWith(SignatureAlgorithm.HS256, "secret")
//                .compact();
//    }
}
