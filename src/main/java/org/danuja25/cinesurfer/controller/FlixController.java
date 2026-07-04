package org.danuja25.cinesurfer.controller;

import com.fasterxml.jackson.core.JsonEncoding;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.dto.NextEpisodeInfo;
import org.danuja25.cinesurfer.service.FlixService;
import org.danuja25.cinesurfer.service.NextEpisodeService;
import org.danuja25.cinesurfer.validation.OnCreate;
import org.danuja25.cinesurfer.validation.OnUpdate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.util.List;
import java.util.Map;

import static org.danuja25.cinesurfer.util.EndpointNaming.FLIX;

@RestController
@RequestMapping(FLIX)
@Validated
@Tag(name = "Flix", description = "CRUD and search operations for movies, TV shows, and documentaries")
public class FlixController {

    private final FlixService flixService;
    private final NextEpisodeService nextEpisodeService;

    public FlixController(FlixService flixService, NextEpisodeService nextEpisodeService) {
        this.flixService = flixService;
        this.nextEpisodeService = nextEpisodeService;
    }

    @Operation(summary = "List all flixes (paginated)", description = "Returns a paginated list of all flixes, sorted by name by default.")
    @ApiResponse(responseCode = "200", description = "Page of flixes returned successfully")
    @GetMapping
    public ResponseEntity<Page<Flix>> getAllFlixes(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(flixService.getAllFlixes(pageable));
    }

    @Operation(summary = "Get recent flixes", description = "Returns the N most recently modified flixes.")
    @ApiResponse(responseCode = "200", description = "List of recent flixes")
    @GetMapping("/recent")
    public ResponseEntity<List<Flix>> getRecentFlixes(
            @Parameter(description = "Number of recent flixes to return", example = "10")
            @RequestParam(name = "n", defaultValue = "10") int n) {
        return ResponseEntity.ok(flixService.getRecentFlixes(n));
    }

    @Operation(summary = "Get flix by ID", description = "Returns a single flix by its database ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Flix found"),
            @ApiResponse(responseCode = "404", description = "Flix not found", content = @Content)
    })
    @GetMapping("/{id}")
    public ResponseEntity<Flix> getFlixById(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("id") @Positive long id) {
        return flixService.getFlix(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @Operation(summary = "Stream all flixes", description = "Streams all flixes as a JSON array using chunked transfer encoding. Suitable for large exports.")
    @ApiResponse(responseCode = "200", description = "Streaming JSON array of flixes")
    @GetMapping("/stream")
    public ResponseEntity<StreamingResponseBody> streamAllFlixes() {
        StreamingResponseBody stream = outputStream -> {
            try (JsonGenerator generator = new JsonFactory().createGenerator(outputStream, JsonEncoding.UTF8)) {
                generator.writeStartArray();
                flixService.streamAllFlixes().forEach(flix -> {
                    try {
                        generator.writeObject(flix);
                    } catch (IOException e) {
                        throw new UncheckedIOException(e);
                    }
                });
                generator.writeEndArray();
            }
        };
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body(stream);
    }

    @Operation(summary = "Create a new flix", description = "Creates a new flix entry. Requires EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Flix created successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content)
    })
    @PostMapping
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<Flix> createFlix(@Validated(OnCreate.class) @RequestBody FlixDto flixDto) {
        Flix flix = flixService.createFlix(flixDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(flix);
    }

    @Operation(summary = "Update an existing flix", description = "Updates a flix by ID. Requires EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Flix updated successfully"),
            @ApiResponse(responseCode = "400", description = "Validation error", content = @Content),
            @ApiResponse(responseCode = "403", description = "Insufficient permissions", content = @Content),
            @ApiResponse(responseCode = "404", description = "Flix not found", content = @Content)
    })
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<Flix> updateFlix(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("id") @Positive long id,
            @Validated(OnUpdate.class) @RequestBody FlixDto flixDto) {
        Flix flix = flixService.updateFlix(id, flixDto);
        return ResponseEntity.ok(flix);
    }

    @Operation(summary = "Search flixes", description = "Search flixes by various criteria including name, type, year, IMDb ID, disk, and path.")
    @ApiResponse(responseCode = "200", description = "Matching flixes returned")
    @PostMapping("/search")
    public ResponseEntity<List<Flix>> search(@RequestBody FlixSearchParams params) {
        return ResponseEntity.ok(flixService.search(params));
    }

    @Operation(summary = "Find flixes by cast member", description = "Returns all flixes featuring the given cast member (identified by IMDb ID).")
    @ApiResponse(responseCode = "200", description = "Flixes for cast member returned")
    @PostMapping("/searchByCast/{castId}")
    public ResponseEntity<List<Flix>> searchByCast(
            @Parameter(description = "Cast member IMDb ID", example = "nm0000123")
            @PathVariable("castId") String castImdbId) {
        return ResponseEntity.ok(flixService.getFlixesForCast(castImdbId));
    }



    @Operation(summary = "Assign IMDb ID to a flix", description = "Associates an IMDb ID with the given flix.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "IMDb ID assigned successfully"),
            @ApiResponse(responseCode = "404", description = "Flix not found", content = @Content)
    })
    @PostMapping("/{id}/imdb")
    public ResponseEntity<Void> updateImdbId(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("id") long id,
            @Parameter(description = "IMDb ID to assign", example = "tt1234567")
            @RequestParam("imdbId") String imdbId) {
        flixService.assignImdbId(id, imdbId);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Update flix name", description = "Updates the catalog name of a flix by ID. Requires EDITOR role.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Flix name updated successfully"),
            @ApiResponse(responseCode = "400", description = "Invalid request payload", content = @Content),
            @ApiResponse(responseCode = "404", description = "Flix not found", content = @Content)
    })
    @PutMapping("/{id}/name")
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<Flix> updateName(
            @Parameter(description = "Flix database ID", example = "1")
            @PathVariable("id") long id,
            @RequestBody Map<String, String> payload) {
        String newName = payload.get("name");
        if (newName == null || newName.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Flix flix = flixService.updateName(id, newName.trim());
        return ResponseEntity.ok(flix);
    }

    @Operation(summary = "Get next episode schedule", description = "Returns the next episode air dates for all favourite TV shows using TMDB data.")
    @ApiResponse(responseCode = "200", description = "List of next episode info for favourite TV series")
    @GetMapping("/next-episodes")
    public ResponseEntity<List<NextEpisodeInfo>> getNextEpisodes() {
        return ResponseEntity.ok(nextEpisodeService.getNextEpisodesForFavourites());
    }
}
