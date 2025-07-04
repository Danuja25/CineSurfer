package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.role.RoleEntity;
import org.danuja25.cinesurfer.datatransfer.Role;
import org.mapstruct.Mapper;

@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity, Role> {
}
