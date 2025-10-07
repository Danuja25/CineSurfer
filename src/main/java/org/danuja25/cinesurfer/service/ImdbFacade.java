package org.danuja25.cinesurfer.service;

import org.apache.commons.lang3.StringUtils;
import org.danuja25.cinesurfer.crawler.CastPhotoCrawler;
import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.crawler.PosterCrawler;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;

@Service
public class ImdbFacade {
    private final ImdbCrawler crawler;
    private final PosterCrawler posterCrawler;
    private final CastPhotoCrawler photoCrawler;

    public ImdbFacade(ImdbCrawler crawler, PosterCrawler posterCrawler, CastPhotoCrawler photoCrawler) {
        this.crawler = crawler;
        this.posterCrawler = posterCrawler;
        this.photoCrawler = photoCrawler;
    }

    public void fillFlixData(Collection<Flix> flixes) {
        var unsuccessfulLinks = new ArrayList<String>();
        flixes.forEach(flix -> {
            System.out.println("Retrieving data for " + flix.getName());
            enrichFlixData(flix, unsuccessfulLinks);
        });
        unsuccessfulLinks.forEach(System.out::println);
    }

    public boolean enrichFlixData(Flix flix, ArrayList<String> unsuccessfulLinks) {
        if(StringUtils.isBlank(flix.getImdbId())) {
            crawler.findImdbId(flix).ifPresentOrElse(flix::setImdbId, () -> unsuccessfulLinks.add(flix.getName()));
        }
        if(StringUtils.isBlank(flix.getImdbId())) return false;

        crawler.fillCastAndTags(flix);
        posterCrawler.downloadPoster(flix);
        photoCrawler.downloadPosters(flix.getCast());
        return true;
    }
}
