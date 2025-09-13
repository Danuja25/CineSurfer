package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.danuja25.cinesurfer.util.ImdbUtils;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collection;

@Service
public class CastPhotoCrawler {

    private static final String TITLE_URL = "https://www.imdb.com/name/";

    public CastPhotoCrawler() {
    }

    public void downloadPosters(Collection<CastMember> cast) {
        cast.stream()
                .filter(f -> f.imdbId() != null && !f.imdbId().isBlank())
                .forEach(this::downloadPoster);
    }

    public void downloadPoster(CastMember member) {
        try {
            var doc = Jsoup.connect(TITLE_URL + member.imdbId()).get();
            var imageBytes = ImdbUtils.downloadImage(doc);
            var photo = new CastPhoto(null, imageBytes, member);
            member.setPhoto(photo);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
