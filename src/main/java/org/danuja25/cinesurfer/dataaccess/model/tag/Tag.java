package org.danuja25.cinesurfer.dataaccess.model.tag;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

import java.util.Set;

@Entity
@Table(name = "tag")
@NoArgsConstructor
@AllArgsConstructor
public class Tag {
    @Id
    @Column(unique = true)
    private String name;
    private String imdbCode;
    @ManyToMany(mappedBy = "tags")
    @JsonIgnore
    private Set<FlixEntity> flixSet;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImdbCode() {
        return imdbCode;
    }

    public void setImdbCode(String imdbCode) {
        this.imdbCode = imdbCode;
    }

    public Set<FlixEntity> getFlixSet() {
        return flixSet;
    }

    public void setFlixSet(Set<FlixEntity> flixSet) {
        this.flixSet = flixSet;
    }
}
