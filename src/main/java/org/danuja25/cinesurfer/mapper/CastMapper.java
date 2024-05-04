package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.mapstruct.Mapper;

@Mapper
public interface CastMapper extends BaseMapper<CastMemberEntity, CastMember> {
}
