package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.datatransfer.Poster;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface PosterMapper extends BaseMapper<PosterEntity, Poster> {
}
