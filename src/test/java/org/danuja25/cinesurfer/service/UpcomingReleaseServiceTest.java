package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.upcomingrelease.UpcomingReleaseEntity;
import org.danuja25.cinesurfer.dataaccess.model.upcomingrelease.UpcomingReleaseRepository;
import org.danuja25.cinesurfer.datatransfer.UpcomingReleaseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UpcomingReleaseServiceTest {

    @Mock
    private UpcomingReleaseRepository repository;

    @InjectMocks
    private UpcomingReleaseService service;

    private UpcomingReleaseEntity mockEntity;

    @BeforeEach
    void setUp() {
        mockEntity = new UpcomingReleaseEntity();
        mockEntity.setId(1L);
        mockEntity.setTmdbId(123L);
        mockEntity.setTitle("Test Title");
        mockEntity.setReleaseDate(LocalDate.of(2025, 5, 1));
        mockEntity.setPosterPath("/path.jpg");
        mockEntity.setOverview("Overview test");
        mockEntity.setSourceType("COLLECTION");
        mockEntity.setSourceName("Test Collection");
        mockEntity.setStatus("PLANNED");
        mockEntity.setSyncedAt(LocalDateTime.now());
    }

    @Test
    void testGetAllReleases() {
        when(repository.findAllByOrderByReleaseDateAsc()).thenReturn(List.of(mockEntity));

        List<UpcomingReleaseDto> results = service.getAllReleases();

        assertNotNull(results);
        assertEquals(1, results.size());
        UpcomingReleaseDto dto = results.get(0);
        assertEquals(1L, dto.id());
        assertEquals("Test Title", dto.title());
        assertEquals("COLLECTION", dto.sourceType());
    }

    @Test
    void testGetReleasesBySourceType() {
        when(repository.findBySourceTypeOrderByReleaseDateAsc("COLLECTION")).thenReturn(List.of(mockEntity));

        List<UpcomingReleaseDto> results = service.getReleasesBySourceType("COLLECTION");

        assertNotNull(results);
        assertEquals(1, results.size());
        UpcomingReleaseDto dto = results.get(0);
        assertEquals(1L, dto.id());
        assertEquals("Test Title", dto.title());
        assertEquals("COLLECTION", dto.sourceType());
    }
}
