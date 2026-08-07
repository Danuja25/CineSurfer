package org.danuja25.cinesurfer.service;

import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.dataaccess.model.user.UserEntity;
import org.danuja25.cinesurfer.dataaccess.model.user.UserRepository;
import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ProcessingException;
import org.danuja25.cinesurfer.mapper.UserMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.security.access.prepost.PreFilter;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.userMapper = Mappers.getMapper(UserMapper.class);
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

            log.info("Processing user login: username={}, keycloakId={}, roles={}",
                    username, keycloakId, roles);

            return createOrUpdateUserInternal(
                    keycloakId,
                    username,
                    email,
                    firstName,
                    lastName,
                    roles);

        } catch (Exception e) {
            log.error("Error creating/updating user from JWT", e);
            throw new ProcessingException("Failed to process user authentication", e);
        }
    }

    @PreFilter("hasRole('ADMIN') or filterObject == authentication.name")
    public void deleteUsers(List<String> usernames) {
        usernames.forEach(this::deleteUserByUsername);
    }

    @Transactional
    public User createOrUpdateUserInternal(String keycloakId, String username, String email,
            String firstName, String lastName, List<String> roles) {

        if (keycloakId == null || keycloakId.isBlank()) {
            throw new IllegalArgumentException("Keycloak ID cannot be null or empty");
        }

        Optional<UserEntity> existingUser = userRepository.findByKeycloakId(keycloakId);

        UserEntity userEntity;
        if (existingUser.isPresent()) {
            log.debug("Updating existing user with Keycloak ID: {}", keycloakId);
            userEntity = existingUser.get();

            // Update user information
            userEntity.setUsername(username);
            userEntity.setEmail(email);
            userEntity.setFirstName(firstName);
            userEntity.setLastName(lastName);
            userEntity.updateLastLogin();
        } else {
            log.info("Creating new user with Keycloak ID: {}", keycloakId);
            userEntity = new UserEntity(keycloakId, username, email);
            userEntity.setFirstName(firstName);
            userEntity.setLastName(lastName);
            userEntity.updateLastLogin();
        }

        userEntity = userRepository.save(userEntity);

        return userMapper.daoToDto(userEntity, roles);
    }

    public User getCurrentUser(String keycloakId, List<String> roles) {
        return getUserByKeycloakId(keycloakId, roles)
                .orElseThrow(() -> new ProcessingException("User not found: " + keycloakId));
    }

    public Optional<User> getUserByKeycloakId(String keycloakId, List<String> roles) {
        return userRepository.findByKeycloakId(keycloakId)
                .map(entity -> userMapper.daoToDto(entity, roles));
    }

    public Optional<User> getUserByUsername(String username, List<String> roles) {
        return userRepository.findByUsername(username)
                .map(entity -> userMapper.daoToDto(entity, roles));
    }

    private void deleteUserByUsername(String username) {
        Optional<UserEntity> user = userRepository.findByUsername(username);
        user.ifPresent(userRepository::delete);
    }
}