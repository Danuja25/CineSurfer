package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;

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
        when(flixRepository.pageIdsByName(anyString(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        flixHandler.getFlixes(params);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(flixRepository).pageIdsByName(anyString(), captor.capture());
        assertEquals(0, captor.getValue().getPageNumber());
    }
    @Test
    void getFlixesWithoutPosterAndCastReturnsList() {
        FlixEntity entity = new FlixEntity();
        when(flixRepository.findByPosterIsNullAndCastIsEmpty()).thenReturn(List.of(entity));

        var result = flixHandler.getFlixesWithoutPosterAndCast();

        assertEquals(1, result.size());
        verify(flixRepository).findByPosterIsNullAndCastIsEmpty();
    }
}
