package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Poster;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.danuja25.cinesurfer.lowlatency.CrawlerTelemetryEvent;
import org.danuja25.cinesurfer.lowlatency.TelemetryService;
import org.danuja25.cinesurfer.service.RateLimitingService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import static java.util.Objects.isNull;
import static org.danuja25.cinesurfer.util.ImdbUtils.downloadImage;

@Service
public class PosterCrawler {

    private static final String CRAWLER_NAME = "PosterCrawler";
    private static final String TITLE_URL = "https://www.imdb.com/title/";
    private static final String IMDB_HOST = "imdb.com";
    private static final Logger LOGGER = LoggerFactory.getLogger(PosterCrawler.class);

    private final RateLimitingService rateLimitingService;
    private final TelemetryService telemetryService;

    public PosterCrawler(RateLimitingService rateLimitingService, TelemetryService telemetryService) {
        this.rateLimitingService = rateLimitingService;
        this.telemetryService = telemetryService;
    }

    public void downloadPosters(List<Flix> flixes) {
        int successCount = 0;
        int skipCount = 0;
        int errorCount = 0;

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.STARTED,
                0, flixes.size(), "Downloading posters for " + flixes.size() + " flixes");

        for (Flix flix : flixes) {
            if (flix.getImdbId() == null || flix.getImdbId().isBlank()) {
                skipCount++;
                continue;
            }

            if (!isNull(flix.getPoster())) {
                skipCount++;
                continue;
            }

            try {
                downloadPoster(flix);
                successCount++;
                telemetryService.recordEvent(CRAWLER_NAME,
                        CrawlerTelemetryEvent.EventType.ITEM_FOUND,
                        successCount, 1, flix.getName());
            } catch (RateLimitExceededException e) {
                LOGGER.warn("Rate limit exceeded while downloading posters. Downloaded: {}, Remaining: {}",
                        successCount, flixes.size() - successCount - skipCount);
                break; // Stop processing on rate limit
            } catch (Exception e) {
                LOGGER.error("Failed to download poster for {}", flix.getName(), e);
                errorCount++;
            }
        }

        LOGGER.info("Poster download complete. Success: {}, Skipped: {}, Errors: {}",
                successCount, skipCount, errorCount);

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.COMPLETED,
                successCount, flixes.size(),
                "Success: " + successCount + ", Skipped: " + skipCount + ", Errors: " + errorCount);
    }

    public void downloadPoster(Flix flix) {
        if (!rateLimitingService.tryConsumeWithWait(IMDB_HOST, Duration.ofSeconds(30))) {
            throw new RateLimitExceededException("IMDb rate limit exceeded while downloading poster");
        }

        try {
            Document doc = Jsoup.connect(TITLE_URL + flix.getImdbId()).get();
            byte[] imageBytes = downloadImage(doc);

            if (imageBytes == null) {
                LOGGER.warn("No poster image found for {}", flix.getName());
                return;
            }

            Poster poster = new Poster(null, imageBytes, flix.getId());
            flix.setPoster(poster);
            LOGGER.debug("Downloaded poster for {}", flix.getName());
        } catch (IOException e) {
            LOGGER.error("Failed to download poster for {}", flix.getName(), e);
        }
    }
}