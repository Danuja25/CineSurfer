package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/user")
@Tag(name = "User", description = "Current user profile management")
@RequiredArgsConstructor
public class UserController {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;

    @Operation(summary = "Get current user", description = "Returns the profile of the currently authenticated user. Creates or updates the local user record from the JWT claims.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "User profile returned"),
            @ApiResponse(responseCode = "401", description = "Not authenticated or invalid token", content = @Content),
            @ApiResponse(responseCode = "500", description = "Internal error retrieving user", content = @Content)
    })
    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<User> getCurrentUser(Authentication authentication) {
        try {
            if (authentication == null || authentication.getPrincipal() == null) {
                LOGGER.warn("No authentication found in request");
                return ResponseEntity.status(401).build();
            }

            if (!(authentication.getPrincipal() instanceof Jwt)) {
                LOGGER.error("Invalid principal type: {}", authentication.getPrincipal().getClass());
                return ResponseEntity.status(401).build();
            }

            User user = userService.createOrUpdateUser(authentication);
            return ResponseEntity.ok(user);

        } catch (Exception e) {
            LOGGER.error("Error retrieving current user", e);
            return ResponseEntity.status(500).build();
        }
    }
}