package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteEntity;
import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteRepository;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.FavouriteItem;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.danuja25.cinesurfer.mapper.FavouriteMapper;
import org.mapstruct.factory.Mappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FavouriteService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FavouriteService.class);

    private final FavouriteRepository favouriteRepository;
    private final FlixRepository flixRepository;
    private final FavouriteMapper favouriteMapper;

    public FavouriteService(FavouriteRepository favouriteRepository, FlixRepository flixRepository) {
        this.favouriteRepository = favouriteRepository;
        this.flixRepository = flixRepository;
        this.favouriteMapper = Mappers.getMapper(FavouriteMapper.class);
    }

    public List<FavouriteItem> getFavourites() {
        return favouriteRepository.findAll()
                .stream()
                .map(favouriteMapper::daoToDtoWithoutCast)
                .toList();
    }

    public FavouriteItem addFavourite(long flixId) {
        if (favouriteRepository.existsByFlixId(flixId)) {
            LOGGER.debug("Flix {} is already a favourite", flixId);
            return favouriteRepository.findByFlixId(flixId)
                    .map(favouriteMapper::daoToDto)
                    .orElseThrow();
        }

        FlixEntity flix = flixRepository.findById(flixId)
                .orElseThrow(() -> new IllegalArgumentException("Flix not found: " + flixId));

        FavouriteEntity entity = new FavouriteEntity();
        entity.setFlix(flix);
        FavouriteEntity saved = favouriteRepository.save(entity);
        LOGGER.info("Added flix {} to favourites", flixId);
        return favouriteMapper.daoToDto(saved);
    }

    @Transactional
    public void removeFavourite(long flixId) {
        favouriteRepository.deleteByFlixId(flixId);
        LOGGER.info("Removed flix {} from favourites", flixId);
    }

    public boolean isFavourite(long flixId) {
        return favouriteRepository.existsByFlixId(flixId);
    }

    /**
     * Get all favourite TV series that have an IMDb ID assigned.
     */
    public List<FavouriteEntity> getFavouriteTvSeries() {
        return favouriteRepository.findByFlixTypeAndImdbIdNotNull(FlixType.TV_SERIES);
    }
}
