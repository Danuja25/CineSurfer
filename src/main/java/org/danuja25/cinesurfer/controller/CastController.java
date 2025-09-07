package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.service.CastService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.CAST;

@RestController
@RequestMapping(CAST)
public class CastController {

    @Autowired
    CastService castService;

    @GetMapping
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<List<CastMember>> search(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "10") int size,
            @RequestParam(value = "sortBy", defaultValue = "name") String sortBy,
            @RequestParam(value = "direction", defaultValue = "asc") String direction) {
        return ResponseEntity.ok(castService.search(name, page, size, sortBy, direction));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')") //Spring method security
    public ResponseEntity<CastMember> searchByCast(@PathVariable("id") String castId) {
        return ResponseEntity.ok(castService.getCastMember(castId));
    }

    @GetMapping("/favourites")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<List<CastMember>> getFavouriteCastMembers() {
        return ResponseEntity.ok(castService.getFavouriteCastMembers());
    }

    @PostMapping("/{id}/favourite")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<Void> addFavourite(@PathVariable("id") String castId) {
        castService.markFavourite(castId);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{id}/favourite")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<Void> removeFavourite(@PathVariable("id") String castId) {
        castService.unmarkFavourite(castId);
        return ResponseEntity.ok().build();
    }
}
