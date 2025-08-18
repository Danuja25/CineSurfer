package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface FlixRepository extends JpaRepository<FlixEntity, Long> {

    List<FlixEntity> findByNameContainingIgnoreCase(String name, Pageable paging);

    @Query(value = "SELECT DISTINCT f FROM FlixEntity f " +
            "LEFT JOIN FETCH f.cast " +
            "LEFT JOIN FETCH f.tags " +
            "LEFT JOIN FETCH f.poster " +
            "WHERE LOWER(f.name) LIKE LOWER(CONCAT('%', :name, '%'))",
            countQuery = "SELECT COUNT(f) FROM FlixEntity f WHERE LOWER(f.name) LIKE LOWER(CONCAT('%', :name, '%'))")
    List<FlixEntity> findByNameContainingIgnoreCaseWithDetails(@Param("name") String name, Pageable paging);

    Collection<FlixEntity> findByNameContainingAndYear(String name, int year);

    @Query("SELECT DISTINCT f FROM FlixEntity f " +
            "LEFT JOIN FETCH f.cast " +
            "LEFT JOIN FETCH f.tags " +
            "LEFT JOIN FETCH f.poster " +
            "WHERE f.name = :name")
    FlixEntity findByNameWithDetails(@Param("name") String name);

    @Query("SELECT DISTINCT f FROM FlixEntity f " +
            "LEFT JOIN FETCH f.cast " +
            "LEFT JOIN FETCH f.tags " +
            "LEFT JOIN FETCH f.poster")
    Collection<FlixEntity> findAllWithDetails();

    @Query("SELECT DISTINCT f FROM FlixEntity f " +
            "LEFT JOIN FETCH f.cast " +
            "LEFT JOIN FETCH f.tags " +
            "LEFT JOIN FETCH f.poster " +
            "WHERE f.imdbId IS NULL")
    Collection<FlixEntity> findByImdbIdIsNullWithDetails();

    // Add a new method to find all flixes by all fields in the FlixEntity class
//    Collection<FlixEntity> findByNameContainingOrYearOrImdbIdOrTitleOrSizeAndDiskAndPath(String name, int year, String imdbId, String title, List<CastMemberEntity> cast, List<Tag> tags, BigDecimal size, String disk, String path);

}
