package org.danuja25.cinesurfer.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.danuja25.cinesurfer.config.KafkaConfig;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.event.FlixEvent;
import org.danuja25.cinesurfer.service.FlixService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FlixKafkaTest {

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private ImdbCrawler imdbCrawler;

    @Mock
    private FlixService flixService;

    private FlixProducer flixProducer;
    private FlixConsumer flixConsumer;

    @BeforeEach
    void setUp() {
        flixProducer = new FlixProducer(kafkaTemplate, objectMapper);
        flixConsumer = new FlixConsumer(imdbCrawler, flixService, objectMapper);
    }

    @Test
    void testProducerSendsEvent() throws Exception {
        FlixEvent event = FlixEvent.builder()
                .flixId(1L)
                .name("Test Movie")
                .eventType(FlixEvent.EventType.CREATED)
                .build();

        when(objectMapper.writeValueAsString(event)).thenReturn("{}");
        when(kafkaTemplate.send(anyString(), anyString(), anyString()))
                .thenReturn(CompletableFuture.completedFuture(null));

        flixProducer.sendFlixCreatedEvent(event);

        verify(kafkaTemplate).send(eq(KafkaConfig.TOPIC_FLIX_CREATED), eq("1"), anyString());
    }

    @Test
    void testConsumerProcessesEvent() throws Exception {
        String payload = "{\"flixId\":1,\"eventType\":\"CREATED\"}";
        FlixEvent event = FlixEvent.builder()
                .flixId(1L)
                .eventType(FlixEvent.EventType.CREATED)
                .build();

        when(objectMapper.readValue(payload, FlixEvent.class)).thenReturn(event);

        Flix flix = new Flix();
        flix.setId(1L);
        flix.setName("Test Movie");
        when(flixService.getFlix(1L)).thenReturn(Optional.of(flix));

        flixConsumer.consumeFlixEvent(payload);

        verify(flixService).getFlix(1L);
        // Since flix has no IMDB ID, it should try to find it
        verify(imdbCrawler).findImdbId(flix);
    }
}
