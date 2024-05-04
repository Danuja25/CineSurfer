package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.service.CastService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import static org.danuja25.cinesurfer.util.EndpointNaming.CAST;

@RestController
@RequestMapping(CAST)
public class CastController {

    @Autowired
    CastService castService;

    @GetMapping
    public ResponseEntity<CastMember> searchByCast(@RequestParam("id") String castId) {
        return ResponseEntity.ok(castService.getCastMember(castId));
    }
}
