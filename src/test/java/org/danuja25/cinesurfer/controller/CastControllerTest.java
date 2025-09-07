package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.service.CastService;
import org.danuja25.cinesurfer.service.MapperService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CastController.class)
@AutoConfigureMockMvc(addFilters = false)
public class CastControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CastService castService;

    @MockBean
    private MapperService mapperService; // to satisfy application context

    @Test
    public void searchInvokesService() throws Exception {
        String name = "john";
        when(castService.search(name)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/cast").param("name", name))
                .andExpect(status().isOk());

        verify(castService).search(name);
    }
}
