package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.service.CastService;
import org.danuja25.cinesurfer.service.MapperService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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

    @MockitoBean
    private CastService castService;

    @MockitoBean
    private MapperService mapperService; // to satisfy application context

    @Test
    public void searchInvokesService() throws Exception {
        String name = "john";
        int page = 1;
        int size = 5;
        String sortBy = "name";
        String direction = "desc";
        when(castService.search(name, page, size, sortBy, direction)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/cast")
                .param("name", name)
                .param("page", String.valueOf(page))
                .param("size", String.valueOf(size))
                .param("sortBy", sortBy)
                .param("direction", direction))
                .andExpect(status().isOk());

        verify(castService).search(name, page, size, sortBy, direction);
    }
}
