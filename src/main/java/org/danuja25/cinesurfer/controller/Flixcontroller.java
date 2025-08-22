package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.service.FlixService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

import static org.danuja25.cinesurfer.util.EndpointNaming.FLIX;

// Todo: Implement filters and interceptors
// Todo: docker
// Todo: kubernetes in azure

@RestController
@RequestMapping(FLIX)
public class Flixcontroller {

    @Autowired
    FlixService flixService;

    @GetMapping("/all")
    public ResponseEntity<List<Flix>> getAllFlixes() {
        return ResponseEntity.ok(flixService.getAllFlixes());
    }

    @PostMapping("/search")
    public ResponseEntity<List<Flix>> search(@RequestBody FlixSearchParams params) {
        return ResponseEntity.ok(flixService.search(params));
    }

    @PostMapping("/searchByCast/{castId}")
    public ResponseEntity<List<Flix>> searchByCast(@PathVariable("castId") String castImdbId) {
        return ResponseEntity.ok(flixService.getFlixesForCast(castImdbId));
    }

    @GetMapping("/imdb/next")
    public ResponseEntity<FlixImdbSearch> nextImdbCandidate() {
        Optional<FlixImdbSearch> next = flixService.getNextFlixForImdb();
        return next.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping("/{id}/imdb")
    public ResponseEntity<Void> updateImdbId(@PathVariable("id") long id, @RequestParam("imdbId") String imdbId) {
        flixService.assignImdbId(id, imdbId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public ResponseEntity<Void> updateFlix(@PathVariable("id") long id, @RequestBody Flix flix) {
        flixService.updateFlix(id, flix);
        return ResponseEntity.ok().build();
    }

}