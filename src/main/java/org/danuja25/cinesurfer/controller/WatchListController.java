package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.service.WatchListService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.WATCH_LIST;

@RestController
@RequestMapping(WATCH_LIST)
public class WatchListController {

    @Autowired
    private WatchListService watchListService;

    @GetMapping
    public ResponseEntity<List<WatchListItem>> getWatchList() {
        return ResponseEntity.ok(watchListService.getWatchList());
    }

    @PostMapping
    public ResponseEntity<WatchListItem> addToWatchList(@RequestBody WatchListItem watchListItem) {
        return ResponseEntity.ok(watchListService.addToWatchList(watchListItem));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeFromWatchList(@PathVariable("id") long id) {
        watchListService.removeFromWatchList(id);
        return ResponseEntity.noContent().build();
    }
}
