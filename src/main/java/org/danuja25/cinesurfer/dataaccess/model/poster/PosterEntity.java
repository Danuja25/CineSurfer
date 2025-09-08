package org.danuja25.cinesurfer.dataaccess.model.poster;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;

@Entity
@Table(name = "poster")
public class PosterEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(name = "image", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] image;

    @OneToOne
    @JoinColumn(name = "flix_id", nullable = false, unique = true)
    @JsonIgnore
    private FlixEntity flix;

    public PosterEntity() {
    }

    public PosterEntity(byte[] image, FlixEntity flix) {
        this.image = image;
        this.flix = flix;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public byte[] getImage() {
        return image;
    }

    public void setImage(byte[] image) {
        this.image = image;
    }

    public FlixEntity getFlix() {
        return flix;
    }

    public void setFlix(FlixEntity flix) {
        this.flix = flix;
    }
}
