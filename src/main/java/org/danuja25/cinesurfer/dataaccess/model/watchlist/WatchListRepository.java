package org.danuja25.cinesurfer.dataaccess.model.watchlist;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface WatchListRepository extends JpaRepository<WatchListEntity, Long> {

    @Override
    @Query("""
            select wl
            from WatchListEntity wl
            join fetch wl.flix f
            """)
    List<WatchListEntity> findAll(Sort sort);
}
