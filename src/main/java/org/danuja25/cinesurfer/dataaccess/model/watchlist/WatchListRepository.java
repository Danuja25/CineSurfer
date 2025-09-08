package org.danuja25.cinesurfer.dataaccess.model.watchlist;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface WatchListRepository extends JpaRepository<WatchListEntity, Long> {

    @Override
    @EntityGraph(value = "watchList.flixOnly", type = EntityGraph.EntityGraphType.FETCH)
    List<WatchListEntity> findAll(Sort sort);

    // Option 2: Create a method with cast but no photos using attributePaths
    @EntityGraph(attributePaths = {"flix", "flix.poster", "flix.cast", "flix.tags"})
    List<WatchListEntity> findAllByOrderByWatchOrder();

    // Alternative with JPQL - explicitly excludes photo join
    @Query("""
            SELECT DISTINCT wl
            FROM WatchListEntity wl
            JOIN FETCH wl.flix f
            LEFT JOIN FETCH f.poster
            ORDER BY wl.watchOrder
            """)
    List<WatchListEntity> findAllWithFlixAndCastNoPhotos();

    // Option 4: Minimal data - just flix and poster
    @EntityGraph(attributePaths = {"flix", "flix.poster"})
    List<WatchListEntity> findAllByOrderByWatchOrderAsc();
}
