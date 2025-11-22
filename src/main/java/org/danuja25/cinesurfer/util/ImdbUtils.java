package org.danuja25.cinesurfer.util;

import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;

@Slf4j
public final class ImdbUtils {
    private static final String BASE_URL = "https://www.imdb.com";
    private static final String IMAGE_URL_PREFIX = "https://m.media-amazon.com/images";

    public static byte[] downloadImage(Document doc) throws IOException {
        var link = doc.selectFirst("a.ipc-lockup-overlay");
        if (link == null) {
            return null;
        }
        var href = link.attr("href");
        var posterPage = Jsoup.connect(BASE_URL + href).get();
        var img = posterPage.selectFirst("img[src^='" + IMAGE_URL_PREFIX + "']");
        if (img == null) {
            return null;
        }
        var src = img.attr("src");
        var srcset = img.attr("srcset");
        if (!srcset.isBlank()) {
            var parts = srcset.split(",");
            var last = parts[parts.length - 1].trim().split(" ")[0];
            if (last.startsWith(IMAGE_URL_PREFIX)) {
                src = last;
            }
        }
        log.debug("Downloading image from: {}", src);
        return Jsoup.connect(src).ignoreContentType(true).execute().bodyAsBytes();
    }
}
