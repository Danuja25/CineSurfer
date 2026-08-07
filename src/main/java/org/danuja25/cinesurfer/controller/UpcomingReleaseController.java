package org.danuja25.cinesurfer.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.UpcomingReleaseDto;
import org.danuja25.cinesurfer.service.UpcomingReleaseService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;



/**
 * REST controller serving upcoming movie releases to the Flutter app.
 * <p>
 * This is a read-only endpoint. Background syncing is managed by the
 * standalone {@code release-scout} microservice.
 */
@RestController
@RequestMapping("/api/v1/upcoming")
@Tag(name = "Upcoming Releases", description = "Read-only access to upcoming and missing releases")
public class UpcomingReleaseController {

    private final UpcomingReleaseService upcomingReleaseService;

    public UpcomingReleaseController(UpcomingReleaseService upcomingReleaseService) {
        this.upcomingReleaseService = upcomingReleaseService;
    }

    @Operation(summary = "Get all upcoming releases", description = "Returns all upcoming and missing releases, sorted by release date.")
    @GetMapping
    public ResponseEntity<List<UpcomingReleaseDto>> getAllReleases() {
        return ResponseEntity.ok(upcomingReleaseService.getAllReleases());
    }

    @Operation(summary = "Get collection-based releases", description = "Returns only upcoming releases discovered via favourite collections (sequels).")
    @GetMapping("/collections")
    public ResponseEntity<List<UpcomingReleaseDto>> getCollectionReleases() {
        return ResponseEntity.ok(upcomingReleaseService.getReleasesBySourceType("COLLECTION"));
    }

    @Operation(summary = "Get cast-based releases", description = "Returns only upcoming releases discovered via favourite cast members.")
    @GetMapping("/cast")
    public ResponseEntity<List<UpcomingReleaseDto>> getCastReleases() {
        return ResponseEntity.ok(upcomingReleaseService.getReleasesBySourceType("CAST_MEMBER"));
    }
}
