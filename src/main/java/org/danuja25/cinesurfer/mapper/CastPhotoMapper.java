package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface CastPhotoMapper extends BaseMapper<CastPhotoEntity, CastPhoto> {

    @Override
    @Mapping(target = "member", ignore = true)
    CastPhoto daoToDto(CastPhotoEntity dao);

    @Override
    @Mapping(target = "member", ignore = true)
    CastPhotoEntity dtoToDao(CastPhoto dto);
}
