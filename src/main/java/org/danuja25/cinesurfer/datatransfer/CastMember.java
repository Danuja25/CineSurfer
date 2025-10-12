package org.danuja25.cinesurfer.datatransfer;

import org.apache.commons.lang3.StringUtils;

import java.util.HashSet;
import java.util.Set;

public record CastMember(
        String name,
        String imdbId,
        CastPhoto photo,
        Set<Flix> flixSet,
        boolean favourite
) {
    // Compact constructor for validation/defaults
    public CastMember {
        if (flixSet == null) {
            flixSet = new HashSet<>();
        }
    }

    public CastMember withPhoto(CastPhoto photo) {
        return new CastMember(name, imdbId, photo, flixSet, favourite);
    }

    public boolean isValid() {
        return StringUtils.isNotBlank(imdbId);
    }
}