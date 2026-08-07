package org.danuja25.cinesurfer.service;

import jakarta.persistence.EntityManager;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListEntity;
import org.danuja25.cinesurfer.dataaccess.model.watchlist.WatchListRepository;
import org.danuja25.cinesurfer.datatransfer.WatchListItem;
import org.danuja25.cinesurfer.mapper.WatchListMapper;
import org.danuja25.cinesurfer.aop.VerifyOwnership;
import org.mapstruct.factory.Mappers;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WatchListService {

    private final EntityManager entityManager;
    private final WatchListRepository watchListRepository;
    private final WatchListMapper watchListMapper;

    public WatchListService(EntityManager entityManager, WatchListRepository watchListRepository) {
        this.entityManager = entityManager;
        this.watchListRepository = watchListRepository;
        this.watchListMapper = Mappers.getMapper(WatchListMapper.class);
    }

    public WatchListItem addToWatchList(WatchListItem watchListItem) {
        WatchListEntity watchListEntity = watchListMapper.dtoToDao(watchListItem);
        watchListEntity.setWatchOrder(getNextWatchOrder());
        WatchListEntity saved = watchListRepository.save(watchListEntity);
        return watchListMapper.daoToDto(saved);
    }

    public List<WatchListItem> getWatchList() {
        return watchListRepository.findAllWithFlixAndCastNoPhotos()
                .stream()
                .map(watchListMapper::daoToDtoWithoutCast)
                .toList();
    }

    @VerifyOwnership(resourceType = "WatchList", idParamName = "id")
    public void removeFromWatchList(long id) {
        watchListRepository.deleteById(id);
    }

    private long getNextWatchOrder() {
        Long currentMaxWatchOrder = entityManager
                .createQuery("SELECT COALESCE(MAX(w.watchOrder), 0) FROM WatchListEntity w", Long.class)
                .getSingleResult();
        return currentMaxWatchOrder + 1;
    }
}
