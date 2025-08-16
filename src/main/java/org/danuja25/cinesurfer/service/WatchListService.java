package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.handler.WatchListHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WatchListService {

    private final WatchListHandler watchListHandler;

    @Autowired
    public WatchListService(WatchListHandler watchListHandler) {
        this.watchListHandler = watchListHandler;
    }

    public WatchListItem addToWatchList(WatchListItem watchListItem) {
        return watchListHandler.addToWatchList(watchListItem);
    }

    public List<WatchListItem> getWatchList() {
        return watchListHandler.getWatchList();
    }

    public void removeFromWatchList(long id) {
        watchListHandler.removeFromWatchList(id);
    }
}
