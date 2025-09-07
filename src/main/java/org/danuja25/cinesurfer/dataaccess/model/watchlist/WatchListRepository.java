package org.danuja25.cinesurfer.dataaccess.model.watchlist;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WatchListRepository extends JpaRepository<WatchListEntity, Long> {

    @Override
    @EntityGraph(value = "watchList.flixAndCastWithoutPhoto", type = EntityGraph.EntityGraphType.FETCH)
    List<WatchListEntity> findAll(Sort sort);
}
