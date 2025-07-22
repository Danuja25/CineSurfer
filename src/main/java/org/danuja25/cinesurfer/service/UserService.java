package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.handler.UserHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserHandler userHandler;

    @Autowired
    public UserService(UserHandler userHandler) {
        this.userHandler = userHandler;
    }

    public User createOrUpdateUser(Authentication authentication) {
        Jwt jwt = (Jwt) authentication.getPrincipal();

        String keycloakId = jwt.getSubject();
        String username = jwt.getClaimAsString("preferred_username");
        String email = jwt.getClaimAsString("email");

        return userHandler.createOrGetUser(Long.parseLong(keycloakId), username, email);

    }

}
