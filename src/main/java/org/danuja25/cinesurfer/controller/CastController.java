package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.service.CastService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import lombok.RequiredArgsConstructor;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.CAST;

@RestController
@RequestMapping(CAST)
@Tag(name = "Cast", description = "Search cast members and manage cast favourites")
@RequiredArgsConstructor
public class CastController {

    private final CastService castService;

    @Operation(summary = "Search cast members", description = "Returns cast members, optionally filtered by name. Supports pagination and sorting.")
    @ApiResponse(responseCode = "200", description = "List of matching cast members")
    @GetMapping
    public ResponseEntity<List<CastMember>> search(
            @Parameter(description = "Name filter (partial match)", example = "Tom Hanks")
            @RequestParam(value = "name", required = false) String name,
            @Parameter(description = "Page number (0-indexed)", example = "0")
            @RequestParam(value = "page", defaultValue = "0") int page,
            @Parameter(description = "Page size", example = "10")
            @RequestParam(value = "size", defaultValue = "10") int size,
            @Parameter(description = "Sort field", example = "name")
            @RequestParam(value = "sortBy", defaultValue = "name") String sortBy,
            @Parameter(description = "Sort direction (asc/desc)", example = "asc")
            @RequestParam(value = "direction", defaultValue = "asc") String direction) {
        return ResponseEntity.ok(castService.search(name, page, size, sortBy, direction));
    }

    @Operation(summary = "Get cast member by ID", description = "Returns a single cast member by their IMDb ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cast member found"),
            @ApiResponse(responseCode = "404", description = "Cast member not found", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<CastMember> searchByCast(
            @Parameter(description = "Cast member IMDb ID", example = "nm0000123")
            @PathVariable("id") String castId) {
        return ResponseEntity.ok(castService.getCastMember(castId));
    }

    @Operation(summary = "Get favourite cast members", description = "Returns the user's favourite cast members.")
    @ApiResponse(responseCode = "200", description = "List of favourite cast members")
    @GetMapping("/favourites")
    public ResponseEntity<List<CastMember>> getFavouriteCastMembers() {
        return ResponseEntity.ok(castService.getFavouriteCastMembers());
    }

    @Operation(summary = "Mark cast member as favourite", description = "Adds a cast member to the user's favourites. Requires VIEWER or EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cast member marked as favourite"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    })
    @PostMapping("/{id}/favourite")
    @PreAuthorize("hasRole('VIEWER') or hasRole('EDITOR')")
    public ResponseEntity<Void> addFavourite(
            @Parameter(description = "Cast member IMDb ID", example = "nm0000123")
            @PathVariable("id") String castId) {
        castService.markFavourite(castId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Remove cast member from favourites", description = "Removes a cast member from the user's favourites. Requires VIEWER or EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Cast member removed from favourites"),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    })
    @DeleteMapping("/{id}/favourite")
    @PreAuthorize("hasRole('VIEWER') or hasRole('EDITOR')")
    public ResponseEntity<Void> removeFavourite(
            @Parameter(description = "Cast member IMDb ID", example = "nm0000123")
            @PathVariable("id") String castId) {
        castService.unmarkFavourite(castId);
        return ResponseEntity.ok().build();
    }
    @Operation(summary = "Upload all cast photos to blob storage",
            description = "Uploads all cast member photos from the database to Azure Blob Storage (Azurite). Requires EDITOR role.")
    @ApiResponse(responseCode = "200", description = "Upload summary returned")
    @PostMapping("/photos/upload-to-blob")
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<java.util.Map<String, Object>> uploadCastPhotosToBlob() {
        int[] result = castService.uploadAllCastPhotosToBlob();
        return ResponseEntity.ok(java.util.Map.of(
                "uploaded", result[0],
                "skipped", result[1],
                "errors", result[2]
        ));
    }
}
