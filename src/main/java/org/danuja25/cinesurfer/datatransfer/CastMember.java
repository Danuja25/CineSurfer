package org.danuja25.cinesurfer.datatransfer;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

import java.util.HashSet;
import java.util.Set;

public record CastMember(String name, String imdbId, CastPhoto photo, Set<FlixEntity> flixSet) {
    public CastMember {
        if (flixSet == null) {
            flixSet = new HashSet<>();
        }
    }
}
