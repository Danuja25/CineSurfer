package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;

@Service
public class PosterCrawler {

    private static final String TITLE_URL = "https://www.imdb.com/title/";
    private static final String BASE_URL = "https://www.imdb.com";

    private final PosterRepository posterRepository;

    public PosterCrawler(PosterRepository posterRepository) {
        this.posterRepository = posterRepository;
    }

    public void downloadPosters(List<FlixEntity> flixes) {
        flixes.stream()
                .filter(f -> f.getImdbId() != null && !f.getImdbId().isBlank())
                .forEach(this::downloadPoster);
    }

    public void downloadPoster(FlixEntity flix) {
        try {
            Document doc = Jsoup.connect(TITLE_URL + flix.getImdbId()).get();
            Element link = doc.selectFirst("a.ipc-lockup-overlay");
            if (link == null) {
                return;
            }
            String href = link.attr("href");
            Document posterPage = Jsoup.connect(BASE_URL + href).get();
            Element img = posterPage.selectFirst("img");
            if (img == null) {
                return;
            }
            String src = img.attr("src");
            byte[] imageBytes = Jsoup.connect(src).ignoreContentType(true).execute().bodyAsBytes();

            PosterEntity poster = new PosterEntity();
            poster.setImage(imageBytes);
            poster.setFlix(flix);
            posterRepository.save(poster);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
