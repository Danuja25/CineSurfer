package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.TAG;

@RestController
@RequestMapping(TAG)
@Tag(name = "Tags", description = "Browse, search, and manage genre/keyword tags and tag favourites")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "Search tags", description = "Returns all tags, optionally filtered by name substring.")
    @ApiResponse(responseCode = "200", description = "List of matching tags")
    @GetMapping
    public ResponseEntity<List<org.danuja25.cinesurfer.datatransfer.Tag>> searchTags(
            @Parameter(description = "Optional tag name filter", example = "Science Fiction")
            @RequestParam(value = "name", required = false) String name) {
        return ResponseEntity.ok(tagService.search(name));
    }

    @Operation(summary = "Get flixes for a tag", description = "Returns all flixes associated with the given tag name.")
    @ApiResponse(responseCode = "200", description = "List of flixes for the tag")
    @GetMapping("/{name}/flixes")
    public ResponseEntity<List<Flix>> getFlixesForTag(
            @Parameter(description = "Tag name", example = "Science Fiction")
            @PathVariable("name") String name) {
        return ResponseEntity.ok(tagService.getFlixesForTag(name));
    }

    @Operation(summary = "Get favourite tags", description = "Returns the user's favourite tags.")
    @ApiResponse(responseCode = "200", description = "List of favourite tags")
    @GetMapping("/favourites")
    public ResponseEntity<List<org.danuja25.cinesurfer.datatransfer.Tag>> getFavouriteTags() {
        return ResponseEntity.ok(tagService.getFavouriteTags());
    }

    @Operation(summary = "Mark tag as favourite", description = "Adds a tag to the user's favourites. Requires VIEWER or EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tag marked as favourite"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    })
    @PostMapping("/{name}/favourite")
    @PreAuthorize("hasRole('VIEWER') or hasRole('EDITOR')")
    public ResponseEntity<Void> addFavourite(
            @Parameter(description = "Tag name", example = "Science Fiction")
            @PathVariable("name") String name) {
        tagService.markFavourite(name);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Remove tag from favourites", description = "Removes a tag from the user's favourites. Requires VIEWER or EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tag removed from favourites"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    })
    @DeleteMapping("/{name}/favourite")
    @PreAuthorize("hasRole('VIEWER') or hasRole('EDITOR')")
    public ResponseEntity<Void> removeFavourite(
            @Parameter(description = "Tag name", example = "Science Fiction")
            @PathVariable("name") String name) {
        tagService.unmarkFavourite(name);
        return ResponseEntity.ok().build();
    }
}
