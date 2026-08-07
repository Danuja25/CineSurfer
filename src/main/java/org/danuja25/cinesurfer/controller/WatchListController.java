package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.service.WatchListService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.WATCH_LIST;

@RestController
@RequestMapping(WATCH_LIST)
@Tag(name = "Watch List", description = "Manage the user's personal watch list")
@RequiredArgsConstructor
public class WatchListController {

    private final WatchListService watchListService;

    @Operation(summary = "Get watch list", description = "Returns all items in the user's watch list.")
    @ApiResponse(responseCode = "200", description = "Watch list returned successfully")
    @GetMapping
    public ResponseEntity<List<WatchListItem>> getWatchList() {
        return ResponseEntity.ok(watchListService.getWatchList());
    }

    @Operation(summary = "Add to watch list", description = "Adds a flix to the user's watch list with optional status.")
    @ApiResponse(responseCode = "200", description = "Item added to watch list")
    @PostMapping
    public ResponseEntity<WatchListItem> addToWatchList(@RequestBody WatchListItem watchListItem) {
        return ResponseEntity.ok(watchListService.addToWatchList(watchListItem));
    }

    @Operation(summary = "Remove from watch list", description = "Removes an item from the user's watch list by its ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Item removed from watch list"),
            @ApiResponse(responseCode = "404", description = "Watch list item not found", content = @Content)
    })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> removeFromWatchList(
            @Parameter(description = "Watch list item ID", example = "1")
            @PathVariable("id") long id) {
        watchListService.removeFromWatchList(id);
        return ResponseEntity.noContent().build();
    }
}
