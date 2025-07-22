package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.user.UserEntity;
import org.danuja25.cinesurfer.dataaccess.model.user.UserRepository;
import org.danuja25.cinesurfer.datatransfer.User;
import org.danuja25.cinesurfer.mapper.UserMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserHandler {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Autowired
    public UserHandler(UserRepository userRepository) {
        this.userRepository = userRepository;
        this.userMapper = Mappers.getMapper(UserMapper.class);
    }

    public User createOrGetUser(final long id, final String username, final String email) {
        Optional<UserEntity> existingUser = userRepository.findById(id);

        if (existingUser.isPresent()) {
            UserEntity user = existingUser.get();
            user.setUsername(username);
            user.setEmail(email);
            userRepository.save(user);
            return userMapper.daoToDto(user);
        } else {
            UserEntity newUser = new UserEntity(username, email, null);
            return userMapper.daoToDto(newUser);
        }
    }
}
