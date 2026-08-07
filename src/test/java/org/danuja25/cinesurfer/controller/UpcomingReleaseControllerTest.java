package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.datatransfer.UpcomingReleaseDto;
import org.danuja25.cinesurfer.service.UpcomingReleaseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class UpcomingReleaseControllerTest {

    private MockMvc mockMvc;

    @Mock
    private UpcomingReleaseService upcomingReleaseService;

    @InjectMocks
    private UpcomingReleaseController controller;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void testGetAllReleases() throws Exception {
        UpcomingReleaseDto dto = new UpcomingReleaseDto(1L, 123L, "Test Movie", LocalDate.of(2025, 1, 1), "/poster.jpg", "Overview", "COLLECTION", "Source", "PLANNED", null);
        when(upcomingReleaseService.getAllReleases()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/upcoming")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Movie"))
                .andExpect(jsonPath("$[0].sourceType").value("COLLECTION"));
    }

    @Test
    void testGetCollectionReleases() throws Exception {
        UpcomingReleaseDto dto = new UpcomingReleaseDto(1L, 123L, "Test Movie", LocalDate.of(2025, 1, 1), "/poster.jpg", "Overview", "COLLECTION", "Source", "PLANNED", null);
        when(upcomingReleaseService.getReleasesBySourceType("COLLECTION")).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/upcoming/collections")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Movie"))
                .andExpect(jsonPath("$[0].sourceType").value("COLLECTION"));
    }

    @Test
    void testGetCastReleases() throws Exception {
        UpcomingReleaseDto dto = new UpcomingReleaseDto(2L, 456L, "Cast Movie", LocalDate.of(2026, 1, 1), "/poster2.jpg", "Overview2", "CAST_MEMBER", "Source2", "PLANNED", null);
        when(upcomingReleaseService.getReleasesBySourceType("CAST_MEMBER")).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/v1/upcoming/cast")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Cast Movie"))
                .andExpect(jsonPath("$[0].sourceType").value("CAST_MEMBER"));
    }
}
