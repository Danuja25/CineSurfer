package org.danuja25.cinesurfer.datatransfer;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

import java.util.HashSet;
import java.util.Set;

public class CastMember {
    private String name;
    private String imdbId;
    private Set<FlixEntity> flixSet;

    public CastMember() {
        flixSet = new HashSet<>();
    }

    public CastMember(String name, String imdbId, Set<FlixEntity> flixSet) {
        this.name = name;
        this.imdbId = imdbId;
        this.flixSet = flixSet;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImdbId() {
        return imdbId;
    }

    public void setImdbId(String imdbId) {
        this.imdbId = imdbId;
    }

    public Set<FlixEntity> getFlixSet() {
        return flixSet;
    }

    public void setFlixSet(Set<FlixEntity> flixSet) {
        this.flixSet = flixSet;
    }
}
