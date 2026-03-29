package org.danuja25.cinesurfer.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.KafkaConfig;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.event.FlixEvent;
import org.danuja25.cinesurfer.service.FlixService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Optional;

import org.springframework.context.annotation.Profile;

@Slf4j
@Service
@RequiredArgsConstructor
@Profile("!local")
public class FlixConsumer {

    private final ImdbCrawler imdbCrawler;
    private final FlixService flixService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = { KafkaConfig.TOPIC_FLIX_CREATED,
            KafkaConfig.TOPIC_FLIX_UPDATED }, groupId = "cinesurfer-crawler-group")
    public void consumeFlixEvent(String payload) {
        try {
            FlixEvent event = objectMapper.readValue(payload, FlixEvent.class);
            log.info("Received event: {}", event);

            if (event.getEventType() == FlixEvent.EventType.CREATED ||
                    event.getEventType() == FlixEvent.EventType.UPDATED ||
                    event.getEventType() == FlixEvent.EventType.IMDB_ID_ASSIGNED) {

                processFlixEnrichment(event.getFlixId());
            }

        } catch (JsonProcessingException e) {
            log.error("Failed to deserialize event payload: {}", payload, e);
        }
    }

    private void processFlixEnrichment(Long flixId) {
        Optional<Flix> flixOpt = flixService.getFlix(flixId);
        if (flixOpt.isEmpty()) {
            log.warn("Flix with ID {} not found during enrichment processing", flixId);
            return;
        }

        Flix flix = flixOpt.get();

        // 1. If no IMDB ID, try to find it
        if (flix.getImdbId() == null || flix.getImdbId().isBlank()) {
            log.info("Attempting to find IMDb ID for flix: {}", flix.getName());
            imdbCrawler.findImdbId(flix).ifPresent(imdbId -> {
                flixService.assignImdbId(flix.getId(), imdbId);
                // Re-fetch to get updated state if needed, or just proceed with the ID
                flix.setImdbId(imdbId);
            });
        }

        // 2. If we have IMDB ID (either existed or just found), enrich cast and tags
        if (flix.getImdbId() != null && !flix.getImdbId().isBlank()) {
            log.info("Enriching cast and tags for flix: {}", flix.getName());
            Flix enrichedFlix = imdbCrawler.fillCastAndTags(flix);
            flixService.saveEnrichedFlix(enrichedFlix);
        }
    }
}
