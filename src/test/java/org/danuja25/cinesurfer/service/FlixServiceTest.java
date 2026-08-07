package org.danuja25.cinesurfer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;

@ExtendWith(MockitoExtension.class)
class FlixServiceTest {

    @Mock
    private FlixRepository flixRepository;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @InjectMocks
    private FlixService flixService;

    @Test
    void shouldReturnFlixesWhenSearching() {
        FlixSearchParams params = new FlixSearchParams(
                "Inception", "MOVIE", 2010, null, null, null, null, false, 0, 20, "name", "asc"
        );

        FlixEntity entity = new FlixEntity();
        entity.setName("Inception");
        
        when(flixRepository.pageIdsByName(any(), any())).thenReturn(new PageImpl<>(List.of(1L)));
        when(flixRepository.findByIdIn(any())).thenReturn(List.of(entity));

        List<Flix> result = flixService.search(params);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Inception");
    }

    @Test
    void getAllFlixesReturnsPage() {
        FlixEntity entity = new FlixEntity();
        Page<FlixEntity> page = new PageImpl<>(List.of(entity));
        
        when(flixRepository.findAll(any(PageRequest.class))).thenReturn(page);

        Page<Flix> result = flixService.getAllFlixes(PageRequest.of(0, 20));

        assertThat(result.getContent()).hasSize(1);
    }
}