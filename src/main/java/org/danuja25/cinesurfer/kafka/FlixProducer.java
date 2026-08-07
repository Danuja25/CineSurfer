package org.danuja25.cinesurfer.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.KafkaConfig;
import org.danuja25.cinesurfer.event.FlixEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@RequiredArgsConstructor
@Profile({"!local", "!test"})
public class FlixProducer {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public void sendFlixCreatedEvent(FlixEvent event) {
        sendEvent(KafkaConfig.TOPIC_FLIX_CREATED, event);
    }

    public void sendFlixUpdatedEvent(FlixEvent event) {
        sendEvent(KafkaConfig.TOPIC_FLIX_UPDATED, event);
    }

    private void sendEvent(String topic, FlixEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, String.valueOf(event.getFlixId()), payload)
                    .whenComplete((result, ex) -> {
                        if (ex == null) {
                            log.info("Sent event to topic {}: {}", topic, event);
                        } else {
                            log.error("Failed to send event to topic {}: {}", topic, event, ex);
                        }
                    });
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event: {}", event, e);
        }
    }
}
