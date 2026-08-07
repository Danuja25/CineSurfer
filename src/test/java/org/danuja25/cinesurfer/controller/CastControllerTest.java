package org.danuja25.cinesurfer.controller;

import org.danuja25.cinesurfer.service.CastService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
public class CastControllerTest {

    private MockMvc mockMvc;

    @Mock
    private CastService castService;

    @InjectMocks
    private CastController castController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(castController).build();
    }

    @Test
    public void searchInvokesService() throws Exception {
        String name = "john";
        when(castService.search(eq(name), anyInt(), anyInt(), anyString(), anyString())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/v1/cast").param("name", name))
                .andExpect(status().isOk());

        verify(castService).search(eq(name), anyInt(), anyInt(), anyString(), anyString());
    }
}
