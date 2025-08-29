package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE,
        uses = {PosterMapper.class, CastMapper.class})
public interface FlixMapper extends BaseMapper<FlixEntity, Flix> {

    @Mapping(target = "cast", ignore = true)
    @Mapping(target = "poster", ignore = true)
    Flix daoToDtoWithoutPosterAndCast(FlixEntity dao);

    @AfterMapping
    default void linkPoster(@MappingTarget FlixEntity flixEntity) {
        if (flixEntity.getPoster() != null) {
            flixEntity.getPoster().setFlix(flixEntity);
        }
    }
}
