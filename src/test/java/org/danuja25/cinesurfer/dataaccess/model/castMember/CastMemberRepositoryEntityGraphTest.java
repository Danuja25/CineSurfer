package org.danuja25.cinesurfer.dataaccess.model.castMember;

import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.service.MapperService;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DataJpaTest
class CastMemberRepositoryEntityGraphTest {

    @Autowired
    private CastMemberRepository castMemberRepository;

    @Autowired
    private TestEntityManager entityManager;

    @MockBean
    private MapperService mapperService; // Just to address the mapper in application class

    @Test
    void findDetailedByImdbIdLoadsPhotoAndFlixPosterButNotCastPhotos() {
        CastMemberEntity main = new CastMemberEntity("Actor", "nm1");
        CastPhotoEntity mainPhoto = new CastPhotoEntity(new byte[]{1}, main);
        main.setPhoto(mainPhoto);
        entityManager.persist(main);
        entityManager.persist(mainPhoto);

        CastMemberEntity coStar = new CastMemberEntity("Co", "nm2");
        CastPhotoEntity coPhoto = new CastPhotoEntity(new byte[]{2}, coStar);
        coStar.setPhoto(coPhoto);
        entityManager.persist(coStar);
        entityManager.persist(coPhoto);

        FlixEntity flix = new FlixEntity();
        flix.setName("Movie");
        flix.setCast(Set.of(main, coStar));
        entityManager.persist(flix);
        PosterEntity poster = new PosterEntity(new byte[]{3}, flix);
        flix.setPoster(poster);
        entityManager.persist(poster);

        entityManager.flush();
        entityManager.clear();

        CastMemberEntity loaded = castMemberRepository.findDetailedByImdbId("nm1");
        assertTrue(Hibernate.isPropertyInitialized(loaded, "photo"));
        FlixEntity loadedFlix = loaded.getFlixSet().iterator().next();
        assertTrue(Hibernate.isPropertyInitialized(loadedFlix, "poster"));
        CastMemberEntity loadedCoStar = loadedFlix.getCast().stream()
                .filter(cm -> cm.getImdbId().equals("nm2"))
                .findFirst().orElseThrow();
        assertFalse(Hibernate.isPropertyInitialized(loadedCoStar, "photo"));
    }
}
