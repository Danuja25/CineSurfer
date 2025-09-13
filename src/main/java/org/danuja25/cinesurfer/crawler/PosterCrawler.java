package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Poster;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

import static java.util.Objects.isNull;
import static org.danuja25.cinesurfer.util.ImdbUtils.downloadImage;

@Service
public class PosterCrawler {

    private static final String TITLE_URL = "https://www.imdb.com/title/";

    public PosterCrawler() {
    }

    public void downloadPosters(List<Flix> flixes) {
        flixes.stream()
                .filter(f -> f.getImdbId() != null && !f.getImdbId().isBlank())
                .filter(f -> isNull(f.getPoster()))
                .forEach(this::downloadPoster);
    }

    public void downloadPoster(Flix flix) {
        try {
            Document doc = Jsoup.connect(TITLE_URL + flix.getImdbId()).get();
            byte[] imageBytes = downloadImage(doc);
            if (imageBytes == null) return;

            Poster poster = new Poster(null, imageBytes, flix.getId());
            flix.setPoster(poster);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


}
