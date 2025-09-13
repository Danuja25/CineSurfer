package org.danuja25.cinesurfer.datatransfer;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class CastMember {
    private final String name;
    private final String imdbId;
    private CastPhoto photo;
    private final Set<Flix> flixSet;
    private final boolean favourite;

    public CastMember(String name, String imdbId, CastPhoto photo, Set<Flix> flixSet, boolean favourite) {
        if (flixSet == null) {
            flixSet = new HashSet<>();
        }
        this.name = name;
        this.imdbId = imdbId;
        this.photo = photo;
        this.flixSet = flixSet;
        this.favourite = favourite;
    }

    public String name() {
        return name;
    }

    public String imdbId() {
        return imdbId;
    }

    public CastPhoto photo() {
        return photo;
    }

    public Set<Flix> flixSet() {
        return flixSet;
    }

    public boolean favourite() {
        return favourite;
    }

    public void setPhoto(CastPhoto photo) {
        this.photo = photo;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj == this) return true;
        if (obj == null || obj.getClass() != this.getClass()) return false;
        var that = (CastMember) obj;
        return Objects.equals(this.name, that.name) &&
                Objects.equals(this.imdbId, that.imdbId) &&
                Objects.equals(this.photo, that.photo) &&
                Objects.equals(this.flixSet, that.flixSet) &&
                this.favourite == that.favourite;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, imdbId, photo, flixSet, favourite);
    }

    @Override
    public String toString() {
        return "CastMember[" +
                "name=" + name + ", " +
                "imdbId=" + imdbId + ", " +
                "photo=" + photo + ", " +
                "flixSet=" + flixSet + ", " +
                "favourite=" + favourite + ']';
    }

}
