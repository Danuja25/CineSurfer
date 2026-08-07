package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteEntity;
import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteRepository;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.FavouriteItem;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class FavouriteServiceTest {

    @Mock
    private FavouriteRepository favouriteRepository;

    @Mock
    private FlixRepository flixRepository;

    @InjectMocks
    private FavouriteService favouriteService;

    private FlixEntity flixEntity;
    private FavouriteEntity favouriteEntity;

    @BeforeEach
    void setUp() {
        flixEntity = new FlixEntity();
        flixEntity.setId(1L);
        flixEntity.setName("Test Movie");
        flixEntity.setType(FlixType.MOVIE);

        favouriteEntity = new FavouriteEntity();
        favouriteEntity.setId(10L);
        favouriteEntity.setFlix(flixEntity);
    }

    @Test
    void getFavourites_ReturnsList() {
        when(favouriteRepository.findAll()).thenReturn(List.of(favouriteEntity));

        List<FavouriteItem> result = favouriteService.getFavourites();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).id()).isEqualTo(10L);
    }

    @Test
    void addFavourite_AlreadyExists_ReturnsExisting() {
        when(favouriteRepository.existsByFlixId(1L)).thenReturn(true);
        when(favouriteRepository.findByFlixId(1L)).thenReturn(Optional.of(favouriteEntity));

        FavouriteItem result = favouriteService.addFavourite(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
        verify(favouriteRepository, never()).save(any());
    }

    @Test
    void addFavourite_NewFlix_SavesAndReturns() {
        when(favouriteRepository.existsByFlixId(1L)).thenReturn(false);
        when(flixRepository.findById(1L)).thenReturn(Optional.of(flixEntity));
        when(favouriteRepository.save(any(FavouriteEntity.class))).thenReturn(favouriteEntity);

        FavouriteItem result = favouriteService.addFavourite(1L);

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(10L);
        verify(favouriteRepository).save(any(FavouriteEntity.class));
    }

    @Test
    void addFavourite_FlixNotFound_ThrowsException() {
        when(favouriteRepository.existsByFlixId(1L)).thenReturn(false);
        when(flixRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> favouriteService.addFavourite(1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Flix not found: 1");
    }

    @Test
    void removeFavourite_DeletesByFlixId() {
        favouriteService.removeFavourite(1L);
        verify(favouriteRepository).deleteByFlixId(1L);
    }

    @Test
    void isFavourite_ReturnsTrueIfExists() {
        when(favouriteRepository.existsByFlixId(1L)).thenReturn(true);
        boolean result = favouriteService.isFavourite(1L);
        assertThat(result).isTrue();
    }

    @Test
    void getFavouriteTvSeries_ReturnsList() {
        when(favouriteRepository.findByFlixTypeAndImdbIdNotNull(FlixType.TV_SERIES))
                .thenReturn(List.of(favouriteEntity));

        List<FavouriteEntity> result = favouriteService.getFavouriteTvSeries();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(10L);
    }
}
