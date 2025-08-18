package org.danuja25.cinesurfer.dataaccess;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Poster;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

@DataJpaTest
class FlixRepositoryTest {

    @Autowired
    private FlixRepository flixRepository;

    private final FlixMapper flixMapper = Mappers.getMapper(FlixMapper.class);

    @Test
    void saveFlixWithPosterDoesNotThrow() {
        Flix flix = new Flix();
        flix.setName("Test Movie");
        flix.setPoster(new Poster(null, new byte[]{1}));

        FlixEntity entity = flixMapper.dtoToDao(flix);

        assertDoesNotThrow(() -> flixRepository.save(entity));
    }
}

