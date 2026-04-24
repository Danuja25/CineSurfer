package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.FavouriteItem;
import org.danuja25.cinesurfer.service.FavouriteService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.FAVOURITES;

@RestController
@RequestMapping(FAVOURITES)
@Tag(name = "Favourites", description = "Manage favourite movies and TV shows for the current user")
public class FavouriteController {

    private final FavouriteService favouriteService;

    public FavouriteController(FavouriteService favouriteService) {
        this.favouriteService = favouriteService;
    }

    @Operation(summary = "List favourites", description = "Returns all favourites for the current user.")
    @ApiResponse(responseCode = "200", description = "List of favourites returned")
    @GetMapping
    public ResponseEntity<List<FavouriteItem>> getFavourites() {
        return ResponseEntity.ok(favouriteService.getFavourites());
    }

    @Operation(summary = "Add a favourite", description = "Adds a flix to the user's favourites by its flix ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Favourite added successfully"),
            @ApiResponse(responseCode = "404", description = "Flix not found", content = @Content)
    })
    @PostMapping("/{flixId}")
    public ResponseEntity<FavouriteItem> addFavourite(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("flixId") long flixId) {
        FavouriteItem item = favouriteService.addFavourite(flixId);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @Operation(summary = "Remove a favourite", description = "Removes a flix from the user's favourites.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Favourite removed successfully"),
            @ApiResponse(responseCode = "404", description = "Favourite not found", content = @Content)
    })
    @DeleteMapping("/{flixId}")
    public ResponseEntity<Void> removeFavourite(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("flixId") long flixId) {
        favouriteService.removeFavourite(flixId);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Check favourite status", description = "Returns true if the given flix is in the user's favourites.")
    @ApiResponse(responseCode = "200", description = "Favourite status returned")
    @GetMapping("/{flixId}/status")
    public ResponseEntity<Boolean> isFavourite(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("flixId") long flixId) {
        return ResponseEntity.ok(favouriteService.isFavourite(flixId));
    }
}
