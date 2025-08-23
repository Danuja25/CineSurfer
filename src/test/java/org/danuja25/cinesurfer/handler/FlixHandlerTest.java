package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Pageable;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FlixHandlerTest {

    @Mock
    private FlixRepository flixRepository;

    private FlixHandler flixHandler;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        flixHandler = new FlixHandler(flixRepository);
    }

    @Test
    void getFlixesAdjustsPageNumber() {
        FlixSearchParams params = new FlixSearchParams("test", null, 0, null, null, null, null, false, 1, 10, "name", "asc");
        when(flixRepository.findDistinctByNameContainingIgnoreCase(anyString(), any(Pageable.class)))
                .thenReturn(Collections.emptyList());

        flixHandler.getFlixes(params);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(flixRepository).findDistinctByNameContainingIgnoreCase(anyString(), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
    }
}
