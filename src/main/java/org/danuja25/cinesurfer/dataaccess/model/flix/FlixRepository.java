package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface FlixRepository extends JpaRepository<FlixEntity, Long> {

    List<FlixEntity> findByNameContainingIgnoreCase(String name, Pageable paging);

    Collection<FlixEntity> findByNameContainingAndYear(String name, int year);

    @Query("SELECT f FROM FlixEntity f JOIN FETCH f.cast JOIN FETCH f.tags WHERE f.name = :name")
    FlixEntity findByNameWithDetails(@Param("name") String name);

    @Query("SELECT f FROM FlixEntity f JOIN FETCH f.cast JOIN FETCH f.tags")
    Collection<FlixEntity> findAllWithDetails();

    @Query("SELECT f FROM FlixEntity f JOIN FETCH f.cast JOIN FETCH f.tags WHERE f.imdbId IS NULL")
    Collection<FlixEntity> findByImdbIdIsNullWithDetails();

    // Add a new method to find all flixes by all fields in the FlixEntity class
//    Collection<FlixEntity> findByNameContainingOrYearOrImdbIdOrTitleOrSizeAndDiskAndPath(String name, int year, String imdbId, String title, List<CastMemberEntity> cast, List<Tag> tags, BigDecimal size, String disk, String path);

}
