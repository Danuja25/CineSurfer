package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.user.UserEntity;
import org.danuja25.cinesurfer.datatransfer.User;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(componentModel = "spring")
public interface UserMapper {

    /**
     * Convert UserEntity to User DTO with roles from JWT
     * Roles are passed separately because they come from Keycloak, not the database
     */
    default User daoToDto(UserEntity entity, List<String> roles) {
        if (entity == null) {
            return null;
        }

        return new User(
                entity.getId(),
                entity.getKeycloakId(),
                entity.getUsername(),
                entity.getEmail(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.isEnabled(),
                roles,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getLastLogin()
        );
    }
}