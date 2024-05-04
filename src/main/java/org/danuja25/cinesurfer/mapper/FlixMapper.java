package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.mapstruct.Mapper;

@Mapper
public interface FlixMapper extends BaseMapper<FlixEntity, Flix> {
}
