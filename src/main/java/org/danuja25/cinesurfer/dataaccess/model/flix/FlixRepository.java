package org.danuja25.cinesurfer.dataaccess.model.flix;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FlixRepository extends JpaRepository<FlixEntity, Long> {

    // Step 1: DB-side paging over IDs only
    @Query("""
         select f.id
         from FlixEntity f
         where lower(f.name) like lower(concat('%', :name, '%'))
         """)
    Page<Long> pageIdsByName(@Param("name") String name, Pageable pageable);

    // Step 2: fetch the graph for those IDs (no paging here)
    @EntityGraph(value = "searchWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findByIdIn(Collection<Long> ids);

    @EntityGraph(value = "searchWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findDistinctByNameContainingIgnoreCase(String name, Pageable paging);

    Collection<FlixEntity> findByNameContainingAndYear(String name, int year);

    @EntityGraph(value = "searchWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    FlixEntity findByName(String name);

    @EntityGraph(value = "flixWithCastNoPhotos", type = EntityGraph.EntityGraphType.FETCH)
    Optional<FlixEntity> findDetailedById(Long id);

    @Query("""
         select f
         from FlixEntity f
         """)
    @EntityGraph(value = "searchWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findAllWithPaging(Pageable pageable);

//    @Override
//    @EntityGraph(attributePaths = {"cast", "tags", "poster"})
//    List<FlixEntity> findAll();

    @Query("""
         select f
         from FlixEntity f
         """)
    @EntityGraph(value = "flixWithoutPosterAndCast", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findAllWithoutPosterAndCast();

    @Query("""
         select f
         from FlixEntity f
         """)
    @EntityGraph(value = "flixWithoutPosterAndCast", type = EntityGraph.EntityGraphType.FETCH)
    Page<FlixEntity> findAllWithoutPosterAndCast(Pageable pageable);

    @Query("""
         select f
         from FlixEntity f
         where f.imdbId is null
         """)
    @EntityGraph(value = "flixWithoutPosterAndCast", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findByImdbIdIsNull();

    @EntityGraph(value = "searchWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    List<FlixEntity> findByPosterIsNullAndCastIsEmpty();

    // Add a new method to find all flixes by all fields in the FlixEntity class
//    Collection<FlixEntity> findByNameContainingOrYearOrImdbIdOrTitleOrSizeAndDiskAndPath(String name, int year, String imdbId, String title, List<CastMemberEntity> cast, List<Tag> tags, BigDecimal size, String disk, String path);

}
