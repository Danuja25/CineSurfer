package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.ImdbSearchResult;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.openqa.selenium.WebDriver;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FlixServiceTest {
    @Mock
    private ImdbCrawler imdbCrawler;

    @Mock
    private FlixHandler flixHandler;

    @Mock
    private CastHandler castHandler;

    @Mock
    private WebDriver driver;

    @InjectMocks
    private FlixService flixService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void searchReturnsListOfFlixes() {
        FlixSearchParams params = new FlixSearchParams("name", "type", 2021, "tt1234567", null, "disk", "path", false, 1, 10, "name", "asc");
        List<Flix> flixList = List.of(new Flix());
        when(flixHandler.getFlixes(params)).thenReturn(flixList);

        List<Flix> result = flixService.search(params);

        assertEquals(flixList, result);
    }

    @Test
    void searchReturnsEmptyListWhenNoFlixesFound() {
        FlixSearchParams params = new FlixSearchParams("name", "type", 2021, "tt1234567", null, "disk", "path", false, 1, 10, "name", "asc");
        when(flixHandler.getFlixes(params)).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.search(params);

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getAllFlixesReturnsListOfFlixes() {
        List<Flix> flixList = List.of(new Flix());
        when(flixHandler.getAllFlixes()).thenReturn(flixList);

        List<Flix> result = flixService.getAllFlixes();

        assertEquals(flixList, result);
    }

    @Test
    void getAllFlixesReturnsEmptyListWhenNoFlixes() {
        when(flixHandler.getAllFlixes()).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.getAllFlixes();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getAllFlixesWithoutPosterAndCastReturnsListOfFlixes() {
        List<Flix> flixList = List.of(new Flix());
        when(flixHandler.getAllFlixesWithoutPosterAndCast()).thenReturn(flixList);

        List<Flix> result = flixService.getAllFlixesWithoutPosterAndCast();

        assertEquals(flixList, result);
    }

    @Test
    void getAllFlixesWithoutPosterAndCastReturnsEmptyListWhenNoFlixes() {
        when(flixHandler.getAllFlixesWithoutPosterAndCast()).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.getAllFlixesWithoutPosterAndCast();

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getFlixesForCastReturnsListOfFlixes() {
        String castImdbId = "nm0000001";
        List<Flix> flixList = List.of(new Flix());
        when(castHandler.getFlixesForCast(castImdbId)).thenReturn(flixList);

        List<Flix> result = flixService.getFlixesForCast(castImdbId);

        assertEquals(flixList, result);
    }

    @Test
    void getFlixesForCastReturnsEmptyListWhenNoFlixesFound() {
        String castImdbId = "nm0000001";
        when(castHandler.getFlixesForCast(castImdbId)).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.getFlixesForCast(castImdbId);

        assertEquals(Collections.emptyList(), result);
    }

    @Test
    void getSeriesProcessesMoviesCorrectly() {
        List<Flix> movies = new ArrayList<>();
        Flix movie = new Flix();
        movie.setPath("C:\\Movies\\Some.Movie.2021.1080p.BluRay.x264.YTS");
        movie.setName("Some Movie 2021");
        movies.add(movie);

        flixService.getSeries(driver, movies);

        verify(imdbCrawler, times(1)).fillImdbDetails(eq(driver), anyList(), eq(movie), eq(true));
    }

    @Test
    void populateImdbIdsProcessesFlixesWithNameAndYear() {
        Flix valid = new Flix();
        valid.setName("Test Movie");
        valid.setYear(2020);

        Flix invalid = new Flix();
        invalid.setName("NoYear");
        invalid.setYear(0);

        List<Flix> flixes = new ArrayList<>();
        flixes.add(valid);
        flixes.add(invalid);

        when(flixHandler.getFlixesWithoutImdbid()).thenReturn(flixes);

        when(imdbCrawler.findImdbId(eq(valid))).thenReturn(java.util.Optional.of("tt123"));

        flixService.populateImdbIds();

        verify(imdbCrawler, times(1)).findImdbId(eq(valid));
        verify(imdbCrawler, never()).findImdbId(eq(invalid));
    }

    @Test
    void getNextFlixForImdbReturnsMatches() {
        Flix flix = new Flix();
        flix.setName("Test");
        flix.setYear(2020);
        when(flixHandler.getFlixesWithoutImdbid()).thenReturn(List.of(flix));
        List<ImdbSearchResult> matches = List.of(new ImdbSearchResult("tt1", "Test", 2020, null));
        when(imdbCrawler.searchImdb(flix)).thenReturn(matches);

        var result = flixService.getNextFlixForImdb();

        assertTrue(result.isPresent());
        assertEquals(flix, result.get().flix());
        assertEquals(matches, result.get().matches());
    }

    @Test
    void assignImdbIdDelegatesToHandler() {
        flixService.assignImdbId(1L, "tt123");
        verify(flixHandler).updateImdbId(1L, "tt123");
    }

    @Test
    void updateFlixDelegatesToHandler() {
        Flix flix = new Flix();
        flixService.updateFlix(1L, flix);
        verify(flixHandler).updateFlix(1L, flix);
    }
}
