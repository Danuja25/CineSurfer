package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Poster;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PosterMapper extends BaseMapper<PosterEntity, Poster> {

    @Override
    @Mapping(source = "flix.id", target = "flixId")
    Poster daoToDto(PosterEntity dao);

    @Override
    @Mapping(target = "flix", ignore = true)
    PosterEntity dtoToDao(Poster dto);

    @AfterMapping
    default void linkFlix(Poster dto, @MappingTarget PosterEntity dao) {
        if (dto.flixId() != null) {
            FlixEntity flix = new FlixEntity();
            flix.setId(dto.flixId());
            dao.setFlix(flix);
        }
    }
}
