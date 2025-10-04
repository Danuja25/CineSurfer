package org.danuja25.cinesurfer.dataaccess.model.flix;

import jakarta.persistence.*;
import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.persistence.NamedEntityGraphs;
import jakarta.validation.constraints.Digits;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.datatransfer.FlixType;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@NamedEntityGraphs({
        @NamedEntityGraph(
                name = "searchWithoutPhoto",
                attributeNodes = {
                        @NamedAttributeNode("poster")
                }
        ),
        // Graph for loading FlixEntity without poster or cast members
        @NamedEntityGraph(
                name = "flixWithoutPosterAndCast"
        ),
        @NamedEntityGraph(
                name = "flixWithCastNoPhotos",
                attributeNodes = {
                        @NamedAttributeNode("poster"),
                        @NamedAttributeNode("cast"),  // Load cast but not their photos
                        @NamedAttributeNode("tags")
                }
        )
})
@Entity
@Table(name = "flix", indexes = {
        @Index(name = "idx_flix_name", columnList = "name")
})
public class FlixEntity implements Serializable {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @Column(length = 255)
    private String name;
    @Enumerated(EnumType.STRING)
    private FlixType type;
    private int year;
    private String imdbId;
    private String title;
    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private Set<CastMemberEntity> cast;
    @ManyToMany(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private Set<Tag> tags;
    @OneToOne(mappedBy = "flix", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private PosterEntity poster;
    @Column(updatable = false)
    private int rating;
    @Digits(integer=5, fraction=2)
    private BigDecimal size;
    private String disk;
    private String path;
    private boolean isDeleted;

    public FlixEntity() {
        cast = new HashSet<>();
        tags = new HashSet<>();
    }

    public FlixEntity(String name, String disk, String path, BigDecimal size) {
        this();
        this.name = name;
        this.disk = disk;
        this.path = path;
        this.size = size;
    }

    public FlixEntity(String name, int year, String imdbId, String title, Set<CastMemberEntity> cast, Set<Tag> tags, int rating, BigDecimal size, String disk, String path) {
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

    public Set<CastMemberEntity> getCast() {
        return Collections.unmodifiableSet(cast);
    }

    public void setCast(Set<CastMemberEntity> cast) {
        this.cast = new HashSet<>(cast);
    }

    public PosterEntity getPoster() {
        return poster;
    }

    public void setPoster(PosterEntity poster) {
        this.poster = poster;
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

    public void setRating(int rating) {
        this.rating = rating;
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

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FlixEntity that = (FlixEntity) o;
        return Objects.equals(getName(), that.getName()) && Objects.equals(getDisk(), that.getDisk()) && Objects.equals(getPath(), that.getPath());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getName(), getDisk(), getPath());
    }
}
