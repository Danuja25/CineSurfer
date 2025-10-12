package org.danuja25.cinesurfer.dataaccess.model.castMember;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.ToString;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.hibernate.annotations.LazyToOne;
import org.hibernate.annotations.LazyToOneOption;

import jakarta.persistence.NamedAttributeNode;
import jakarta.persistence.NamedEntityGraph;
import jakarta.persistence.NamedSubgraph;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@NamedEntityGraph(
        name = "castMember.withFlixes",
        attributeNodes = {
                @NamedAttributeNode("photo"),
                @NamedAttributeNode(value = "flixSet", subgraph = "flixWithPoster")
        },
        subgraphs = {
                @NamedSubgraph(name = "flixWithPoster", attributeNodes = {
                        @NamedAttributeNode("poster")
                })
        }
)
@Entity
@Table(name = "cast_member")
public class CastMemberEntity {
    private String name;

    @Id
    @Column(unique = true)
    @NotBlank
    private String imdbId;

    @OneToOne(mappedBy = "member", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @LazyToOne(LazyToOneOption.NO_PROXY)
    private CastPhotoEntity photo;

    private boolean favourite;

    @ManyToMany(mappedBy = "cast", cascade = {CascadeType.MERGE, CascadeType.PERSIST})
    @ToString.Exclude
    @JsonIgnore
    Set<FlixEntity> flixSet;

    public CastMemberEntity(String name, String imdbId) {
        this.name = name;
        this.imdbId = imdbId;
    }

    public CastMemberEntity() {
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

    public CastPhotoEntity getPhoto() {
        return photo;
    }

    public void setPhoto(CastPhotoEntity photo) {
        this.photo = photo;
    }

    public boolean isFavourite() {
        return favourite;
    }

    public void setFavourite(boolean favourite) {
        this.favourite = favourite;
    }

    public Set<FlixEntity> getFlixSet() {
        return Collections.unmodifiableSet(flixSet);
    }

    public void setFlixSet(Set<FlixEntity> flixSet) {
        this.flixSet = new HashSet<>(flixSet);
    }
}
