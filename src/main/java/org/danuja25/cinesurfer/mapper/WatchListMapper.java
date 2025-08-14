package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.mapstruct.Mapper;

@Mapper
public interface WatchListMapper extends BaseMapper<WatchListEntity, WatchListItem>{
}
