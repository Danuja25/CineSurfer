package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.user.UserEntity;
import org.danuja25.cinesurfer.dataaccess.model.user.UserRepository;
import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.mapper.UserMapper;
import org.mapstruct.factory.Mappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class UserHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserHandler.class);

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Autowired
    public UserHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.userMapper = Mappers.getMapper(UserMapper.class);
    }

    @Transactional
    public User createOrUpdateUser(String keycloakId, String username, String email,
                                   String firstName, String lastName, List<String> roles) {

        if (keycloakId == null || keycloakId.isBlank()) {
            throw new IllegalArgumentException("Keycloak ID cannot be null or empty");
        }

        Optional<UserEntity> existingUser = userRepository.findByKeycloakId(keycloakId);

        UserEntity userEntity;
        if (existingUser.isPresent()) {
            LOGGER.debug("Updating existing user with Keycloak ID: {}", keycloakId);
            userEntity = existingUser.get();

            // Update user information
            userEntity.setUsername(username);
            userEntity.setEmail(email);
            userEntity.setFirstName(firstName);
            userEntity.setLastName(lastName);
            userEntity.updateLastLogin();
        } else {
            LOGGER.info("Creating new user with Keycloak ID: {}", keycloakId);
            userEntity = new UserEntity(keycloakId, username, email);
            userEntity.setFirstName(firstName);
            userEntity.setLastName(lastName);
            userEntity.updateLastLogin();
        }

        userEntity = userRepository.save(userEntity);

        return userMapper.daoToDto(userEntity, roles);
    }

    public Optional<User> getUserByKeycloakId(String keycloakId, List<String> roles) {
        return userRepository.findByKeycloakId(keycloakId)
                .map(entity -> userMapper.daoToDto(entity, roles));
    }

    public Optional<User> getUserByUsername(String username, List<String> roles) {
        return userRepository.findByUsername(username)
                .map(entity -> userMapper.daoToDto(entity, roles));
    }
}