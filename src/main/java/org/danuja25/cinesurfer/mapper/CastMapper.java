package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface CastMapper extends BaseMapper<CastMemberEntity, CastMember> {

    @Override
    @Mapping(target = "photo", ignore = true)
    @Mapping(target = "flixSet", ignore = true)
    CastMember daoToDto(CastMemberEntity dao);
}
