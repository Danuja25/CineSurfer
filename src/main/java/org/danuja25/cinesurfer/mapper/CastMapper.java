package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE, uses = {CastPhotoMapper.class})
public interface CastMapper extends BaseMapper<CastMemberEntity, CastMember> {

    @Override
    CastMember daoToDto(CastMemberEntity dao);

    @Override
    @Mapping(target = "flixSet", ignore = true)
    CastMemberEntity dtoToDao(CastMember castMember);

    @Named("withoutFlixes")
    @Mapping(target = "flixSet", ignore = true)
    CastMember daoToDtoWithoutFlixes(CastMemberEntity dao);
}
