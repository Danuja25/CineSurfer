package org.danuja25.cinesurfer.handler;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListRepository;
import org.danuja25.cinesurfer.mapper.WatchListMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;

import static java.util.Objects.isNull;

public class WatchListHandler {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WatchListRepository watchListRepository;
    private WatchListMapper watchListMapper;

    public WatchListHandler() {
        this.watchListMapper = Mappers.getMapper(WatchListMapper.class);
    }

    public void addToWatchList() {

    }

    private long getNextWatchorder() {
        CriteriaBuilder criteriaBuilder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = criteriaBuilder.createQuery(Long.class);
        Root<WatchListEntity> root = query.from(WatchListEntity.class);

        query.select(criteriaBuilder.max(root.get("watchOrder")));
        Long currentmaxWatchOrder = entityManager.createQuery(query)
                                         .getSingleResult();
        return isNull(currentmaxWatchOrder) ? 1 : currentmaxWatchOrder + 1;
    }
}
