package org.danuja25.cinesurfer.controller;

import com.fasterxml.jackson.core.JsonEncoding;
import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.io.UncheckedIOException;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.service.FlixService;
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
import java.util.Optional;

import static org.danuja25.cinesurfer.util.EndpointNaming.FLIX;

@RestController
@RequestMapping(FLIX)
@Validated
public class FlixController {

    private final FlixService flixService;

    public FlixController(FlixService flixService) {
        this.flixService = flixService;
    }

    @GetMapping
    public ResponseEntity<Page<Flix>> getAllFlixes(@PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return ResponseEntity.ok(flixService.getAllFlixes(pageable));
    }

    @GetMapping("/recent")
    public ResponseEntity<List<Flix>> getRecentFlixes(@RequestParam(name = "n", defaultValue = "10") int n) {
        return ResponseEntity.ok(flixService.getRecentFlixes(n));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Flix> getFlixById(@PathVariable("id") @Positive long id) {
        return flixService.getFlix(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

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

    @PostMapping
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<Flix> createFlix(@Validated(OnCreate.class) @RequestBody FlixDto flixDto) {
        Flix flix = flixService.createFlix(flixDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(flix);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('EDITOR')")
    public ResponseEntity<Flix> updateFlix(@PathVariable("id") @Positive long id,
            @Validated(OnUpdate.class) @RequestBody FlixDto flixDto) {
        Flix flix = flixService.updateFlix(id, flixDto);
        return ResponseEntity.ok(flix);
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
}
