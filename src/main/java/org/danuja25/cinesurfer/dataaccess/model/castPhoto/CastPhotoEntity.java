package org.danuja25.cinesurfer.dataaccess.model.castPhoto;

import jakarta.persistence.*;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;

@Entity
@Table(name = "cast_photo")
public class CastPhotoEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    @Column(name = "image", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] image;

    @OneToOne
    @JoinColumn(name = "cast_member_imdbId", nullable = false, unique = true)
    private CastMemberEntity member;

    public CastPhotoEntity() {
    }

    public CastPhotoEntity(byte[] image, CastMemberEntity member) {
        this.image = image;
        this.member = member;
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

    public CastMemberEntity getMember() {
        return member;
    }

    public void setMember(CastMemberEntity member) {
        this.member = member;
    }
}
