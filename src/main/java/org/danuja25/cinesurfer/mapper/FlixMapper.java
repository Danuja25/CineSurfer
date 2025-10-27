package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.mapstruct.*;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE,
        uses = {PosterMapper.class, CastMapper.class})
public interface FlixMapper extends BaseMapper<FlixEntity, Flix> {

    @Override
    @Mapping(target = "cast", qualifiedByName = "withoutFlixes")
    Flix daoToDto(FlixEntity dao);

    @Mapping(target = "cast", ignore = true)
    @Mapping(target = "poster", ignore = true)
    @Mapping(target = "tags", ignore = true)
    Flix daoToDtoWithoutPosterAndCast(FlixEntity dao);

    @Mapping(target = "cast", ignore = true)
    @Mapping(target = "tags", ignore = true)
    Flix daoToDtoWithPosterOnly(FlixEntity dao);

    @AfterMapping
    default void linkPoster(@MappingTarget FlixEntity flixEntity) {
        if (flixEntity.getPoster() != null) {
            flixEntity.getPoster().setFlix(flixEntity);
        }
    }
}
