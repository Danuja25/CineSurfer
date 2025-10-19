package org.danuja25.cinesurfer.mapper;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FlixMapperTest {

    private final FlixMapper mapper = Mappers.getMapper(FlixMapper.class);

//    @Test
//    void mappingDoesNotIncludeCastFlixSet() {
//        FlixEntity entity = new FlixEntity();
//        CastMemberEntity castMember = new CastMemberEntity();
//        castMember.setFlixSet(Set.of(entity));
//        entity.setCast(Set.of(castMember));
//
//        Flix dto = mapper.daoToDto(entity);
//
//        assertTrue(dto.getCast().stream().allMatch(c -> c.flixSet().isEmpty()));
//    }
}
