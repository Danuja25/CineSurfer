package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.service.TagService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.danuja25.cinesurfer.util.EndpointNaming.TAG;

@RestController
@RequestMapping(TAG)
public class TagController {

    @Autowired
    private TagService tagService;

    @GetMapping
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<List<Tag>> searchTags(@RequestParam(value = "name", required = false) String name) {
        return ResponseEntity.ok(tagService.search(name));
    }

    @GetMapping("/{name}/flixes")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<List<Flix>> getFlixesForTag(@PathVariable("name") String name) {
        return ResponseEntity.ok(tagService.getFlixesForTag(name));
    }

    @GetMapping("/favourites")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<List<Tag>> getFavouriteTags() {
        return ResponseEntity.ok(tagService.getFavouriteTags());
    }

    @PostMapping("/{name}/favourite")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<Void> addFavourite(@PathVariable("name") String name) {
        tagService.markFavourite(name);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{name}/favourite")
    @PreAuthorize("hasRole('ROLE_VIEWER') or hasRole('ROLE_EDITOR')")
    public ResponseEntity<Void> removeFavourite(@PathVariable("name") String name) {
        tagService.unmarkFavourite(name);
        return ResponseEntity.ok().build();
    }
}
