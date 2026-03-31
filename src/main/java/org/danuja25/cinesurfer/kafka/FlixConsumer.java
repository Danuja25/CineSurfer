package org.danuja25.cinesurfer.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.KafkaConfig;
import org.danuja25.cinesurfer.event.FlixEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@RequiredArgsConstructor
@Profile("!local")
public class FlixConsumer {

    private final ObjectMapper objectMapper;

    @KafkaListener(topics = { KafkaConfig.TOPIC_FLIX_CREATED,
            KafkaConfig.TOPIC_FLIX_UPDATED }, groupId = "cinesurfer-library-group")
    public void consumeFlixEvent(String payload) {
        try {
            FlixEvent event = objectMapper.readValue(payload, FlixEvent.class);
            log.info("Received flix event: type={}, flixId={}, name={}",
                    event.getEventType(), event.getFlixId(), event.getName());

            // Library service just logs events - enrichment is handled by movies-synchronizer
        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize event payload: {}", payload, e);
        }
    }
}
