package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Set;

public interface FlixRepository extends JpaRepository<FlixEntity, Long> {

    Collection<FlixEntity> findByImdbIdIsNull();

    FlixEntity findByName(String name);

    Collection<FlixEntity> findByNameContainingIgnoreCase(String name, Pageable paging);

    Collection<FlixEntity> findByNameContainingAndYear(String name, int year);

    // Add a new method to find all flixes by all fields in the FlixEntity class
    Collection<FlixEntity> findByNameContainingAndYearAndImdbIdAndTitleAndCastAndTagsAndSizeAndDiskAndPath(String name, int year, String imdbId, String title, Set<CastMemberEntity> cast, Set<Tag> tags, BigDecimal size, String disk, String path);

}
