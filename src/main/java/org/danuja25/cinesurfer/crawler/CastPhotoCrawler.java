package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoRepository;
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
public class CastPhotoCrawler {

    private static final String TITLE_URL = "https://www.imdb.com/name/";
    private static final String BASE_URL = "https://www.imdb.com";
    private static final String IMAGE_URL_PREFIX = "https://m.media-amazon.com/images";

    private final CastPhotoRepository photoRepository;

    public CastPhotoCrawler(CastPhotoRepository photoRepository) {
        this.photoRepository = photoRepository;
    }

    public void downloadPosters(List<CastMemberEntity> cast) {
        cast.stream()
                .filter(f -> f.getImdbId() != null && !f.getImdbId().isBlank())
                .forEach(this::downloadPoster);
    }

    public void downloadPoster(CastMemberEntity member) {
        try {
            Document doc = Jsoup.connect(TITLE_URL + member.getImdbId()).get();
            Element link = doc.selectFirst("a.ipc-lockup-overlay");
            if (link == null) {
                return;
            }
            String href = link.attr("href");
            Document posterPage = Jsoup.connect(BASE_URL + href).get();
            Element img = posterPage.selectFirst("img[src^='" + IMAGE_URL_PREFIX + "']");
            if (img == null) {
                return;
            }
            String src = img.attr("src");
            String srcset = img.attr("srcset");
            if (!srcset.isBlank()) {
                String[] parts = srcset.split(",");
                String last = parts[parts.length - 1].trim().split(" ")[0];
                if (last.startsWith(IMAGE_URL_PREFIX)) {
                    src = last;
                }
            }
            System.out.println(src);
            byte[] imageBytes = Jsoup.connect(src).ignoreContentType(true).execute().bodyAsBytes();

//            CastPhotoEntity photo = new CastPhotoEntity();
//            photo.setImage(imageBytes);
//            photo.setMember(member);
//            photoRepository.save(photo);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
