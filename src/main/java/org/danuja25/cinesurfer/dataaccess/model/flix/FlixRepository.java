package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface FlixRepository extends JpaRepository<FlixEntity, Long> {

    @EntityGraph(attributePaths = {"cast", "tags", "poster"})
    List<FlixEntity> findDistinctByNameContainingIgnoreCase(String name, Pageable paging);

    Collection<FlixEntity> findByNameContainingAndYear(String name, int year);

    @EntityGraph(attributePaths = {"cast", "tags", "poster"})
    FlixEntity findByName(String name);

    @Override
    @EntityGraph(attributePaths = {"cast", "tags", "poster"})
    List<FlixEntity> findAll();

    @EntityGraph(attributePaths = {"cast", "tags", "poster"})
    List<FlixEntity> findByImdbIdIsNull();

    // Add a new method to find all flixes by all fields in the FlixEntity class
//    Collection<FlixEntity> findByNameContainingOrYearOrImdbIdOrTitleOrSizeAndDiskAndPath(String name, int year, String imdbId, String title, List<CastMemberEntity> cast, List<Tag> tags, BigDecimal size, String disk, String path);

}
