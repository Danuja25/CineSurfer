package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.user.UserEntity;
import org.danuja25.cinesurfer.datatransfer.User;
import org.mapstruct.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<UserEntity, User> {
}
