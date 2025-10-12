package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.danuja25.cinesurfer.util.ImdbUtils;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CastPhotoCrawler {

    private static final String TITLE_URL = "https://www.imdb.com/name/";

    public CastPhotoCrawler() {
    }

    public Set<CastMember> downloadPosters(Collection<CastMember> cast) {
        return cast.stream()
                .filter(CastMember::isValid)
                .map(this::downloadPoster)
                .collect(Collectors.toSet());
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
