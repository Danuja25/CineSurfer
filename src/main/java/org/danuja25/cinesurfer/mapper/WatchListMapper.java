package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface WatchListMapper extends BaseMapper<WatchListEntity, WatchListItem>{

    // Custom mapping that excludes cast photos even if they're loaded
    @Mapping(target = "flix.cast", ignore = true)
    WatchListItem daoToDtoWithoutCast(WatchListEntity dao);
}
