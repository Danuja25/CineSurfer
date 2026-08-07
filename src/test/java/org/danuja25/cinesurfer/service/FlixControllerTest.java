package org.danuja25.cinesurfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.danuja25.cinesurfer.controller.FlixController;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class FlixControllerTest {

    private MockMvc mockMvc;

    @Mock
    private FlixService flixService;

    @Mock
    private NextEpisodeService nextEpisodeService;

    @InjectMocks
    private FlixController controller;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private FlixDto first;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        first = new FlixDto();
        first.setName("Test Movie 1");
        first.setType(String.valueOf(FlixType.MOVIE));
        first.setYear(2020);

        FlixEntity second = new FlixEntity();
        second.setName("Test Movie 2");
        second.setType(FlixType.MOVIE);
        second.setYear(2021);
        second.setDisk("disk");
        second.setPath("/movies/test2");
        second.setSize(BigDecimal.TEN);
    }

    @Test
    public void searchByCastInvokesService() throws Exception {
        String castId = "nm0000001";
        when(flixService.getFlixesForCast(castId)).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/v1/flix/searchByCast/" + castId))
                .andExpect(status().isOk());

        verify(flixService).getFlixesForCast(castId);
    }

    @Test
    public void updateFlixInvokesService() throws Exception {
        long id = 1L;
        mockMvc.perform(put("/v1/flix/" + id)
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(first)))
                .andExpect(status().isOk());

        verify(flixService).updateFlix(eq(id), any());
    }
}
