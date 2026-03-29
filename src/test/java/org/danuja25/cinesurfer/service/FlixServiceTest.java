package org.danuja25.cinesurfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.outbox.OutboxRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.support.TransactionTemplate;

@ExtendWith(MockitoExtension.class)
class FlixServiceTest {

    @Mock
    private ImdbCrawler imdbCrawler;

    @InjectMocks
    private FlixService flixService;

    @Test
    void shouldReturnFlixesWhenSearching() {
        FlixSearchParams params = new FlixSearchParams(
                "Inception", // name
                "MOVIE", // type
                2010, // year
                null, // imdbId
                null, // size
                null, // disk
                null, // path
                false, // isDeleted
                0, // pageNo
                20, // pageSize
                "name", // sortBy
                "asc" // sortOrder
        );

        List<Flix> expected = List.of(new Flix("Inception", null, null, null));
        when(flixService.getFlixes(params)).thenReturn(expected);

        List<Flix> result = flixService.search(params);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Inception");
    }

    @Test
    void shouldHandleEmptySearchResults() {
        FlixSearchParams params = new FlixSearchParams(
                "NonExistentMovie", // name
                null, // type
                0, // year
                null, // imdbId
                null, // size
                null, // disk
                null, // path
                false, // isDeleted
                0, // pageNo
                20, // pageSize
                "name", // sortBy
                "asc" // sortOrder
        );

        when(flixService.getFlixes(params)).thenReturn(Collections.emptyList());

        List<Flix> result = flixService.search(params);

        assertThat(result).isEmpty();
    }

    @Test
    void getAllFlixesReturnsPage() {
        Page<Flix> page = new PageImpl<>(List.of(new Flix()));
        when(flixService.getAllFlixes(any(PageRequest.class))).thenReturn(page);

        Page<Flix> result = flixService.getAllFlixes(PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
    }

    @Test
    void createFlixDelegatesToHandler() {
        FlixDto dto = new FlixDto();
        dto.setName("New Movie");
        dto.setYear(2024);
        dto.setType("MOVIE");
        dto.setSizeInGB(new BigDecimal("2.5"));

        Flix saved = new Flix();
        saved.setName("New Movie");
        saved.setYear(2024);

        when(flixService.addFlix(any(Flix.class))).thenReturn(saved);

        Flix result = flixService.createFlix(dto);

        assertThat(result).isSameAs(saved);
    }

    @Test
    void updateFlixReturnsUpdatedEntity() {
        FlixDto dto = new FlixDto();
        dto.setName("Updated");
        dto.setType("MOVIE");
        dto.setYear(2023);
        dto.setSizeInGB(new BigDecimal("1.8"));

        Flix updated = new Flix();
        updated.setName("Updated");

        when(flixService.updateFlix(any(Long.class), any(FlixDto.class))).thenReturn(updated);

        Flix result = flixService.updateFlix(1L, dto);

        assertThat(result).isSameAs(updated);
    }

    @Test
    void shouldReturnNextImdbCandidate() {
        Flix flix = new Flix();
        flix.setName("Candidate");
        flix.setYear(2020);

        when(flixService.getFlixesWithoutImdbid()).thenReturn(List.of(flix));
        when(imdbCrawler.searchImdb(flix)).thenReturn(Collections.emptyList());

        Optional<FlixImdbSearch> result = flixService.getNextFlixForImdb();

        assertThat(result).isPresent();
        assertThat(result.get().flix()).isSameAs(flix);
    }

    @Test
    void shouldReturnEmptyWhenNoFlixesNeedImdbData() {
        when(flixService.getFlixesWithoutImdbid()).thenReturn(Collections.emptyList());

        Optional<FlixImdbSearch> result = flixService.getNextFlixForImdb();

        assertThat(result).isEmpty();
    }
}