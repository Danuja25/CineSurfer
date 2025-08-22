package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.controller.Flixcontroller;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = Flixcontroller.class)
@AutoConfigureMockMvc(addFilters = false)
public class FlixControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private FlixService flixService;

    @MockBean
    private MapperService mapperService; // Just to address the mapper in application class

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
                        .content("{}"))
               .andExpect(status().isOk());

        verify(flixService).updateFlix(eq(id), any());
    }
}
