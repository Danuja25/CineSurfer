package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.service.MapperService;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;

@DataJpaTest
class FlixRepositoryEntityGraphTest {

    @Autowired
    private FlixRepository flixRepository;

    @Autowired
    private TestEntityManager entityManager;

    @MockBean
    private MapperService mapperService; // Just to address the mapper in application class

    @Test
    void searchDoesNotLoadCastPhotos() {
        CastMemberEntity member = new CastMemberEntity("Actor", "nm1");
        CastPhotoEntity photo = new CastPhotoEntity(new byte[]{1}, member);
        member.setPhoto(photo);
        entityManager.persist(member);
        entityManager.persist(photo);

        Tag tag = new Tag();
        tag.setName("Action");
        entityManager.persist(tag);

        FlixEntity flix = new FlixEntity();
        flix.setName("Movie");
        flix.getCast().add(member);
        flix.getTags().add(tag);
        entityManager.persist(flix);

        PosterEntity poster = new PosterEntity(new byte[]{1}, flix);
        flix.setPoster(poster);
        entityManager.persist(poster);

        entityManager.flush();
        entityManager.clear();

        List<FlixEntity> result = flixRepository.findByIdIn(List.of(flix.getId()));
        CastMemberEntity loadedMember = result.get(0).getCast().iterator().next();
        assertFalse(Hibernate.isPropertyInitialized(loadedMember, "photo"));
    }
}
