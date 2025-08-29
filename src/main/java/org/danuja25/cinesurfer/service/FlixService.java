package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.ImdbSearchResult;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.openqa.selenium.WebDriver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Service
public class FlixService {
    @Autowired
    private ImdbCrawler imdbCrawler;

    @Autowired
    private FlixHandler flixHandler;

    @Autowired
    private CastHandler castHandler;

    public List<Flix> search(final FlixSearchParams params) {
        return flixHandler.getFlixes(params);
    }

    public List<Flix> getAllFlixes() {
        return flixHandler.getAllFlixes();
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixHandler.getAllFlixEntities();
    }

    public List<Flix> getAllFlixesWithoutPosterAndCast() {
        return flixHandler.getAllFlixesWithoutPosterAndCast();
    }

    public List<Flix> getFlixesForCast(final String castImdbId) {
        return castHandler.getFlixesForCast(castImdbId);
    }

    public Optional<FlixImdbSearch> getNextFlixForImdb() {
        return flixHandler.getFlixesWithoutImdbid()
                          .stream()
                          .filter(flix -> nonNull(flix.getName()) && !flix.getName().isBlank() && flix.getYear() > 0)
                          .findFirst()
                          .map(flix -> new FlixImdbSearch(flix, imdbCrawler.searchImdb(flix)));
    }

    public void assignImdbId(long flixId, String imdbId) {
        flixHandler.updateImdbId(flixId, imdbId);
    }

    public void updateFlix(long id, Flix flix) {
        flixHandler.updateFlix(id, flix);
    }

    public void populateImdbIds() {
        List<Flix> flixes = flixHandler.getFlixesWithoutImdbid();
        List<String> unsuccessful = new ArrayList<>();
        flixes.stream()
              .filter(flix -> nonNull(flix.getName()) && !flix.getName().isBlank() && flix.getYear() > 0)
              .forEach(flix -> imdbCrawler.findImdbId(flix)
                                              .ifPresentOrElse(flix::setImdbId,
                                                      () -> unsuccessful.add(flix.getName() + " " + flix.getYear())));
        flixHandler.saveAll(flixes);
        System.out.println("Total: " + flixes.size());
        System.out.println("Unsuccessful: " + unsuccessful.size());
        unsuccessful.forEach(System.out::println);
    }

    /**
     * For each flix that already has an IMDb id, look up the cast members and
     * tags from IMDb and persist the updated flix.
     */
    public void populateCastAndTags() {
        List<Flix> flixes = flixHandler.getAllFlixes();
        flixes.stream()
              .filter(flix -> nonNull(flix.getImdbId()) && !flix.getImdbId().isBlank())
                .filter(flix -> flix.getCast().isEmpty() || flix.getTags().isEmpty())
              .forEach(imdbCrawler::fillCastAndTags);
        flixHandler.saveAll(flixes);
    }

    public void getSeries(WebDriver driver, List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream().filter(item -> isNull(item.getImdbId()) && !(item.getName().contains("YTS"))).forEach(item -> {
            if(item.getPath().indexOf("Season") > 0) {
                String filteredName = item.getPath().substring((item.getPath().indexOf("\\") + 1), item.getPath().indexOf("Season")).replace(".", " ").trim();
                item.setName(filteredName);
            }
            if(item.getPath().indexOf("S0") > 0) {
                String filteredName = item.getPath().substring((item.getPath().indexOf("\\") + 1), item.getPath().indexOf("S0")).replace(".", " ").trim();
                item.setName(filteredName);
            }
            Matcher matcher = pattern.matcher(item.getName());
            if (matcher.find()) {
                String name = item.getName().substring(0, matcher.start()).replaceAll("[^A-Za-z0-9\\s]+", " ").trim();
                String year = item.getName().substring(matcher.start(), matcher.end(0));
                if (!year.equals("1080")) {
                    item.setName(name);
                    item.setYear(Integer.parseInt(year));
                    imdbCrawler.fillImdbDetails(driver, unsuccessfulLinks, item, true);
                }
            }
        });
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("Other movies misses : " + unsuccessfulLinks.size());
    }
}
