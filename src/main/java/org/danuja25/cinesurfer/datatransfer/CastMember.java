package org.danuja25.cinesurfer.datatransfer;

import java.util.HashSet;
import java.util.Set;

public record CastMember(String name,
                         String imdbId,
                         CastPhoto photo,
                         Set<Flix> flixSet,
                         boolean favourite) {
    public CastMember {
        if (flixSet == null) {
            flixSet = new HashSet<>();
        }
    }
}
