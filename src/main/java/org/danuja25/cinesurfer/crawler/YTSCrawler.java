package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.danuja25.cinesurfer.lowlatency.CrawlerTelemetryEvent;
import org.danuja25.cinesurfer.lowlatency.TelemetryService;
import org.danuja25.cinesurfer.service.RateLimitingService;
import org.danuja25.cinesurfer.util.FileNameParser;
import org.danuja25.cinesurfer.util.FileNameParser.ParseResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static java.util.Objects.isNull;
import static org.danuja25.cinesurfer.datatransfer.FlixType.MOVIE;

@Service
public class YTSCrawler {
    private static final String CRAWLER_NAME = "YTSCrawler";
    private static final String BROWSE_PAGE = "https://yts.mx/browse-movies";
    private static final String YTS_HOST = "yts.mx";
    private static final Logger LOGGER = LoggerFactory.getLogger(YTSCrawler.class);

    private final ImdbCrawler imdbCrawler;
    private final RateLimitingService rateLimitingService;
    private final TelemetryService telemetryService;

    @Autowired
    public YTSCrawler(ImdbCrawler imdbCrawler, RateLimitingService rateLimitingService,
            TelemetryService telemetryService) {
        this.imdbCrawler = imdbCrawler;
        this.rateLimitingService = rateLimitingService;
        this.telemetryService = telemetryService;
    }

    private void waitForRateLimit() {
        if (!rateLimitingService.tryConsume(YTS_HOST)) {
            throw new RateLimitExceededException("YTS rate limit exceeded");
        }
    }

    public List<FlixEntity> fillYTSDetails(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        List<FlixEntity> unsuccessfulMovies = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.STARTED,
                0, movies.size(), "Processing " + movies.size() + " movies");

        movies.forEach(movie -> {
            try {
                updateYTSMovieDetails(unsuccessfulLinks, matchCount, movie);
            } catch (RateLimitExceededException e) {
                LOGGER.warn("Rate limit hit while processing {}", movie.getName());
                unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " Rate limit exceeded");
            }
        });

        unsuccessfulLinks.forEach(System.out::println);
        LOGGER.info("YTS matches: {}", matchCount.get());

        telemetryService.recordEvent(CRAWLER_NAME, CrawlerTelemetryEvent.EventType.COMPLETED,
                matchCount.get(), movies.size(), "Matched: " + matchCount.get());

        return unsuccessfulMovies;
    }

    private void updateYTSMovieDetails(List<String> unsuccessfulLinks, AtomicInteger matchCount, Flix movie) {
        try {
            LOGGER.info("Processing YTS movie {}", movie.getName());
            waitForRateLimit();

            String query = URLEncoder.encode(movie.getName(), StandardCharsets.UTF_8);
            Document doc = Jsoup.connect(BROWSE_PAGE + "/" + query).get();

            Optional<Element> match = doc.select("div.browse-movie-wrap").stream()
                    .filter(e -> {
                        Element titleEl = e.selectFirst(".browse-movie-title");
                        Element yearEl = e.selectFirst(".browse-movie-year");
                        return titleEl != null && yearEl != null &&
                                sanitiseName(titleEl.text()).equalsIgnoreCase(movie.getName()) &&
                                yearEl.text().equals(String.valueOf(movie.getYear()));
                    })
                    .findFirst();

            if (match.isPresent()) {
                Element imdb = match.get().selectFirst("[title=\"IMDb Rating\"]");
                if (imdb != null) {
                    String imdbLink = imdb.attr("href");
                    movie.setImdbId(extractImdbIdFromYTS(imdbLink));
                    imdbCrawler.fillCastAndTags(movie);
                    LOGGER.debug("{} matched with {}", movie.getName(), imdbLink);
                    matchCount.getAndIncrement();
                    telemetryService.recordEvent(CRAWLER_NAME,
                            CrawlerTelemetryEvent.EventType.ITEM_FOUND,
                            matchCount.get(), 1, movie.getName());
                } else {
                    unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " No IMDb link");
                }
            }
        } catch (RateLimitExceededException e) {
            throw e;
        } catch (Exception e) {
            unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " Exception");
            LOGGER.error("Error processing movie {}", movie.getName(), e);
        }
    }

    /**
     * Parse YTS-formatted movie names (parenthesized year format).
     * Example: "Movie Name (2021) [1080p] [YTS.MX]"
     */
    public void getYTSMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();

        movies.stream()
                .filter(item -> item.getName().contains("YTS."))
                .forEach(item -> {
                    try {
                        // YTS uses parenthesized year format, try that first
                        if (item.getName().contains("(") && item.getName().contains(")")) {
                            String movieName = item.getName().substring(0, item.getName().indexOf('(')).trim();
                            String year = item.getName()
                                    .substring(item.getName().indexOf('('), item.getName().indexOf(')'))
                                    .replace("(", "")
                                    .trim();
                            item.setName(movieName);
                            item.setYear(Integer.parseInt(year));
                        } else {
                            // Fallback to FileNameParser
                            ParseResult result = FileNameParser.parse(item.getName());
                            if (result.hasTitle()) {
                                item.setName(result.title());
                            }
                            if (result.hasYear()) {
                                item.setYear(result.year());
                            }
                        }
                        item.setType(MOVIE);
                        updateYTSMovieDetails(unsuccessfulLinks, matchCount, item);
                    } catch (RateLimitExceededException e) {
                        LOGGER.warn("Rate limit exceeded, stopping YTS processing");
                    } catch (Exception e) {
                        LOGGER.error("Error parsing YTS movie: {}", item.getName(), e);
                    }
                });

        unsuccessfulLinks.forEach(System.out::println);
        LOGGER.info("YTS matches: {}", matchCount.get());
        LOGGER.info("YTS misses: {}", unsuccessfulLinks.size());
    }

    /**
     * Parse movie names from filenames using the robust FileNameParser.
     * Replaces the old getRarbgMovies(), getPSAMovies(), and getMovies() methods
     * which had duplicated, fragile regex logic.
     */
    public void parseMovieNames(List<Flix> movies) {
        movies.stream()
                .filter(item -> isNull(item.getImdbId())
                        && item.getYear() == 0)
                .forEach(item -> {
                    ParseResult result = FileNameParser.parse(item.getName());
                    if (result.hasTitle()) {
                        LOGGER.debug("FileNameParser: '{}' -> title='{}', year={}",
                                item.getName(), result.title(), result.year());
                        item.setName(result.title());
                    }
                    if (result.hasYear()) {
                        item.setYear(result.year());
                    }
                    if (result.type() != null && item.getType() == null) {
                        item.setType(result.type());
                    }
                });
    }

    /** @deprecated Use {@link #parseMovieNames(List)} instead */
    @Deprecated
    public void getRarbgMovies(List<Flix> movies) {
        parseMovieNames(movies);
    }

    /** @deprecated Use {@link #parseMovieNames(List)} instead */
    @Deprecated
    public void getPSAMovies(List<Flix> movies) {
        parseMovieNames(movies);
    }

    /** @deprecated Use {@link #parseMovieNames(List)} instead */
    @Deprecated
    public void getMovies(List<Flix> movies) {
        parseMovieNames(movies);
    }

    private static String sanitiseName(String name) {
        if (name.startsWith("[")) {
            return name.replaceFirst("\\[(.*?)\\]", "").trim();
        }
        return name.trim();
    }

    private static String extractImdbIdFromYTS(final String link) {
        return link.replace("https://www.imdb.com/title/", "")
                .replace("/", "");
    }
}