package org.danuja25.cinesurfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

@ExtendWith(MockitoExtension.class)
class FlixServiceTest {

    @Mock
    private ImdbCrawler imdbCrawler;

    @Mock
    private FlixHandler flixHandler;

    @Mock
    private CastHandler castHandler;

    @InjectMocks
    private FlixService flixService;

    @Test
    void shouldReturnFlixesWhenSearching() {
        FlixSearchParams params = new FlixSearchParams();
        params.setName("Inception");
        List<Flix> expected = List.of(new Flix("Inception", null, null, null));
        when(flixHandler.getFlixes(params)).thenReturn(expected);

        List<Flix> result = flixService.search(params);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Inception");
    }

    @Test
    void shouldHandleEmptySearchResults() {
        FlixSearchParams params = new FlixSearchParams();
        params.setName("NonExistentMovie");
        when(flixHandler.getFlixes(params)).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.search(params);

        assertThat(result).isEmpty();
    }

    @Test
    void getAllFlixesReturnsPage() {
        Page<Flix> page = new PageImpl<>(List.of(new Flix()));
        when(flixHandler.getAllFlixes(any(PageRequest.class))).thenReturn(page);

        Page<Flix> result = flixService.getAllFlixes(PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void createFlixDelegatesToHandler() {
        FlixDto dto = new FlixDto();
        dto.setName("New Movie");
        dto.setYear(2024);
        dto.setType("MOVIE");
        Flix saved = new Flix();
        when(flixHandler.addFlix(any(Flix.class))).thenReturn(saved);

        Flix result = flixService.createFlix(dto);

        assertThat(result).isSameAs(saved);
    }

    @Test
    void updateFlixReturnsUpdatedEntity() {
        FlixDto dto = new FlixDto();
        dto.setName("Updated");
        dto.setType("MOVIE");
        Flix updated = new Flix();
        when(flixHandler.updateFlix(any(Long.class), any(Flix.class))).thenReturn(Optional.of(updated));

        Flix result = flixService.updateFlix(1L, dto);

        assertThat(result).isSameAs(updated);
    }

    @Test
    void shouldReturnNextImdbCandidate() {
        Flix flix = new Flix();
        flix.setName("Candidate");
        flix.setYear(2020);
        when(flixHandler.getFlixesWithoutImdbid()).thenReturn(List.of(flix));
        when(imdbCrawler.searchImdb(flix)).thenReturn(Collections.emptyList());

        Optional<FlixImdbSearch> result = flixService.getNextFlixForImdb();

        assertThat(result).isPresent();
        assertThat(result.get().flix()).isSameAs(flix);
    }
}
