package org.danuja25.cinesurfer.datatransfer;

import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

// implement builder for this
public class Flix {
    private long id;
    private String name;
    private FlixType type;
    private int year;
    private String imdbId;
    private String title;
    private Set<CastMember> cast;
    private Set<Tag> tags;
    private Poster poster;
    private int rating;
    private BigDecimal size;
    private String disk;
    private String path;
    private boolean isDeleted;

    public Flix() {
        cast = new HashSet<>();
        tags = new HashSet<>();
        poster = null;
    }

    public Flix(String name, String disk, String path, BigDecimal size) {
        this();
        this.name = name;
        this.disk = disk;
        this.path = path;
        this.size = size;
    }

    public Flix(String name, int year, String imdbId, String title, Set<CastMember> cast, Set<Tag> tags, int rating, BigDecimal size, String disk, String path) {
        this();
        this.name = name;
        this.year = year;
        this.imdbId = imdbId;
        this.title = title;
        this.cast = cast;
        this.tags = tags;
        this.rating = rating;
        this.size = size;
        this.disk = disk;
        this.path = path;
    }

    public Flix(String name, int year, String imdbId, String title, Set<CastMember> cast, Set<Tag> tags, Poster poster, BigDecimal size, String disk, String path, int rating) {
        this(name, year, imdbId, title, cast, tags, rating, size, disk, path);
        this.poster = poster;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FlixType getType() {
        return type;
    }

    public void setType(FlixType type) {
        this.type = type;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public String getImdbId() {
        return imdbId;
    }

    public void setImdbId(String imdbId) {
        this.imdbId = imdbId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public Set<CastMember> getCast() {
        return Collections.unmodifiableSet(cast);
    }

    public void setCast(Set<CastMember> cast) {
        this.cast = new HashSet<>(cast);
    }

    public Set<Tag> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    public void setTags(Set<Tag> tags) {
        this.tags = new HashSet<>(tags);
    }

    public int getRating() {
        return rating;
    }

    public Poster getPoster() {
        return poster;
    }

    public void setPoster(Poster poster) {
        this.poster = poster;
    }

    public BigDecimal getSize() {
        return size;
    }

    public void setSize(BigDecimal size) {
        this.size = size;
    }

    public String getDisk() {
        return disk;
    }

    public void setDisk(String disk) {
        this.disk = disk;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    // Safe equals/hashCode that avoid circular references
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Flix flix = (Flix) o;
        // Only use simple fields for equality, NOT collections
        return Objects.equals(id, flix.id) &&
                Objects.equals(imdbId, flix.imdbId) &&
                Objects.equals(path, flix.path);
    }

    @Override
    public int hashCode() {
        // Only use simple fields for hashCode, NOT collections
        return Objects.hash(id, imdbId, path);
    }

    @Override
    public String toString() {
        // Safe toString that doesn't traverse collections
        return "Flix{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", year=" + year +
                ", imdbId='" + imdbId + '\'' +
                ", type=" + type +
                ", deleted=" + isDeleted +
                ", castCount=" + (cast != null ? cast.size() : 0) +
                ", tagCount=" + (tags != null ? tags.size() : 0) +
                '}';
    }
}
