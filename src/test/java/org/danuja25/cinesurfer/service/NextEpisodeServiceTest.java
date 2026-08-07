package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.favourite.FavouriteEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dto.NextEpisodeInfo;
import org.danuja25.cinesurfer.dto.TmdbTvDetailsResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class NextEpisodeServiceTest {

    @Mock
    private FavouriteService favouriteService;

    @Mock
    private TmdbService tmdbService;

    @InjectMocks
    private NextEpisodeService nextEpisodeService;

    private FavouriteEntity favEntity;
    private FlixEntity flixEntity;

    @BeforeEach
    void setUp() {
        flixEntity = new FlixEntity();
        flixEntity.setId(1L);
        flixEntity.setName("Breaking Bad");
        flixEntity.setImdbId("tt0903747");

        favEntity = new FavouriteEntity();
        favEntity.setId(10L);
        favEntity.setFlix(flixEntity);
    }

    @Test
    void getNextEpisodesForFavourites_TmdbDisabled_ReturnsEmpty() {
        when(tmdbService.isEnabled()).thenReturn(false);

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).isEmpty();
    }

    @Test
    void getNextEpisodesForFavourites_NoFavourites_ReturnsEmpty() {
        when(tmdbService.isEnabled()).thenReturn(true);
        when(favouriteService.getFavouriteTvSeries()).thenReturn(List.of());

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).isEmpty();
    }

    @Test
    void getNextEpisodesForFavourites_TmdbIdNotFound_ReturnsEmpty() {
        when(tmdbService.isEnabled()).thenReturn(true);
        when(favouriteService.getFavouriteTvSeries()).thenReturn(List.of(favEntity));
        when(tmdbService.findTmdbTvIdByImdbId("tt0903747")).thenReturn(Optional.empty());

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).isEmpty();
    }

    @Test
    void getNextEpisodesForFavourites_TvDetailsNotFound_ReturnsEmpty() {
        when(tmdbService.isEnabled()).thenReturn(true);
        when(favouriteService.getFavouriteTvSeries()).thenReturn(List.of(favEntity));
        when(tmdbService.findTmdbTvIdByImdbId("tt0903747")).thenReturn(Optional.of(1396L));
        when(tmdbService.getTvDetails(1396L)).thenReturn(Optional.empty());

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).isEmpty();
    }

    @Test
    void getNextEpisodesForFavourites_Success_MapsCorrectly() {
        when(tmdbService.isEnabled()).thenReturn(true);
        when(favouriteService.getFavouriteTvSeries()).thenReturn(List.of(favEntity));
        when(tmdbService.findTmdbTvIdByImdbId("tt0903747")).thenReturn(Optional.of(1396L));

        TmdbTvDetailsResponse details = new TmdbTvDetailsResponse();
        details.setStatus("Returning Series");
        details.setNumberOfSeasons(5);
        details.setNumberOfEpisodes(62);

        TmdbTvDetailsResponse.Episode nextEp = new TmdbTvDetailsResponse.Episode();
        nextEp.setName("Felina");
        nextEp.setAirDate("2013-09-29");
        nextEp.setSeasonNumber(5);
        nextEp.setEpisodeNumber(16);
        nextEp.setEpisodeType("finale");
        details.setNextEpisodeToAir(nextEp);

        TmdbTvDetailsResponse.Episode lastEp = new TmdbTvDetailsResponse.Episode();
        lastEp.setName("Granite State");
        lastEp.setAirDate("2013-09-22");
        details.setLastEpisodeToAir(lastEp);

        when(tmdbService.getTvDetails(1396L)).thenReturn(Optional.of(details));

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).hasSize(1);
        NextEpisodeInfo info = results.get(0);
        assertThat(info.getFlixId()).isEqualTo(1L);
        assertThat(info.getShowName()).isEqualTo("Breaking Bad");
        assertThat(info.getImdbId()).isEqualTo("tt0903747");
        assertThat(info.getStatus()).isEqualTo("Returning Series");
        assertThat(info.getTotalSeasons()).isEqualTo(5);
        assertThat(info.getTotalEpisodes()).isEqualTo(62);
        
        assertThat(info.getNextEpisodeName()).isEqualTo("Felina");
        assertThat(info.getNextEpisodeAirDate()).isEqualTo("2013-09-29");
        assertThat(info.getNextEpisodeSeasonNumber()).isEqualTo(5);
        assertThat(info.getNextEpisodeNumber()).isEqualTo(16);
        assertThat(info.getNextEpisodeType()).isEqualTo("finale");

        assertThat(info.getLastEpisodeName()).isEqualTo("Granite State");
        assertThat(info.getLastEpisodeAirDate()).isEqualTo("2013-09-22");
    }

    @Test
    void getNextEpisodesForFavourites_Exception_HandledGracefully() {
        when(tmdbService.isEnabled()).thenReturn(true);
        when(favouriteService.getFavouriteTvSeries()).thenReturn(List.of(favEntity));
        when(tmdbService.findTmdbTvIdByImdbId("tt0903747")).thenThrow(new RuntimeException("API Error"));

        List<NextEpisodeInfo> results = nextEpisodeService.getNextEpisodesForFavourites();

        assertThat(results).isEmpty();
    }
}
