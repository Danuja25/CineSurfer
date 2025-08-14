package org.danuja25.cinesurfer.handler;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListRepository;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.mapper.WatchListMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

import static java.util.Objects.isNull;

@Service
public class WatchListHandler {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WatchListRepository watchListRepository;

    private final WatchListMapper watchListMapper;

    public WatchListHandler() {
        this.watchListMapper = Mappers.getMapper(WatchListMapper.class);
    }

    public WatchListItem addToWatchList(WatchListItem watchListItem) {
        WatchListEntity watchListEntity = watchListMapper.dtoToDao(watchListItem);
        watchListEntity.setWatchOrder(getNextWatchorder());
        WatchListEntity saved = watchListRepository.save(watchListEntity);
        return watchListMapper.daoToDto(saved);
    }

    public List<WatchListItem> getWatchList() {
        return watchListRepository.findAll(Sort.by(Sort.Direction.ASC, "watchOrder"))
                                  .stream()
                                  .map(watchListMapper::daoToDto)
                                  .toList();
    }

    public void removeFromWatchList(long id) {
        watchListRepository.deleteById(id);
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
