package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.danuja25.cinesurfer.lowlatency.CrawlerTelemetryEvent;
import org.danuja25.cinesurfer.lowlatency.TelemetryService;
import org.danuja25.cinesurfer.util.ImdbUtils;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Service
public class CastPhotoCrawler {

    private static final String CRAWLER_NAME = "CastPhotoCrawler";
    private static final String TITLE_URL = "https://www.imdb.com/name/";

    private final TelemetryService telemetryService;

    public CastPhotoCrawler(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    public Set<CastMember> downloadPosters(Collection<CastMember> cast) {
        AtomicInteger processedCount = new AtomicInteger(0);

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.STARTED,
                0, cast.size(), "Downloading photos for " + cast.size() + " cast members");

        Set<CastMember> result = cast.stream()
                .filter(CastMember::isValid)
                .map(member -> {
                    // Skip if the member already has a photo
                    if (member.photo() != null && member.photo().image() != null) {
                        return member;
                    }
                    
                    CastMember updated = downloadPoster(member);
                    int count = processedCount.incrementAndGet();
                    telemetryService.recordEvent(CRAWLER_NAME,
                            CrawlerTelemetryEvent.EventType.ITEM_FOUND,
                            count, 1, member.name());
                    return updated;
                })
                .collect(Collectors.toSet());

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.COMPLETED,
                processedCount.get(), cast.size(), "Downloaded: " + processedCount.get());

        return result;
    }

    public CastMember downloadPoster(CastMember member) {
        try {
            var doc = Jsoup.connect(TITLE_URL + member.imdbId()).get();
            var imageBytes = ImdbUtils.downloadImage(doc);
            var photo = new CastPhoto(null, imageBytes, member);
            return member.withPhoto(photo);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return member;
    }
}
