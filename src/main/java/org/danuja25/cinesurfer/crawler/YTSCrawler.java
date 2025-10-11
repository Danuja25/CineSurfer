package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.danuja25.cinesurfer.service.RateLimitingService;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Objects.isNull;
import static org.danuja25.cinesurfer.datatransfer.FlixType.MOVIE;

@Service
public class YTSCrawler {
    private static final String BROWSE_PAGE = "https://yts.mx/browse-movies";
    private static final String YTS_HOST = "yts.mx";
    private static final Logger LOGGER = LoggerFactory.getLogger(YTSCrawler.class);

    private final ImdbCrawler imdbCrawler;
    private final RateLimitingService rateLimitingService;

    @Autowired
    public YTSCrawler(ImdbCrawler imdbCrawler, RateLimitingService rateLimitingService) {
        this.imdbCrawler = imdbCrawler;
        this.rateLimitingService = rateLimitingService;
    }

    /**
     * Helper method to enforce rate limiting for YTS requests
     */
    private void waitForRateLimit() {
        if (!rateLimitingService.tryConsume(YTS_HOST)) {
            throw new RateLimitExceededException("YTS rate limit exceeded");
        }
    }

    public List<FlixEntity> fillYTSDetails(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        List<FlixEntity> unsuccessfulMovies = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();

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
        return unsuccessfulMovies;
    }

    private void updateYTSMovieDetails(List<String> unsuccessfulLinks, AtomicInteger matchCount, Flix movie) {
        try {
            waitForRateLimit(); // Apply rate limiting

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
                } else {
                    unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " No IMDb link");
                }
            }
        } catch (RateLimitExceededException e) {
            throw e; // Re-throw rate limit exceptions
        } catch (Exception e) {
            unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " Exception");
            LOGGER.error("Error processing movie {}", movie.getName(), e);
        }
    }

    public void getYTSMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();

        movies.stream()
                .filter(item -> item.getName().contains("YTS."))
                .forEach(item -> {
                    try {
                        String movieName = item.getName().substring(0, item.getName().indexOf('(')).trim();
                        String year = item.getName()
                                .substring(item.getName().indexOf('('), item.getName().indexOf(')'))
                                .replace("(", "")
                                .trim();
                        item.setName(movieName);
                        item.setYear(Integer.parseInt(year));
                        item.setType(MOVIE);
                        updateYTSMovieDetails(unsuccessfulLinks, matchCount, item);
                    } catch (RateLimitExceededException e) {
                        LOGGER.warn("Rate limit exceeded, stopping YTS processing");
                        return; // Stop processing on rate limit
                    } catch (Exception e) {
                        LOGGER.error("Error parsing YTS movie: {}", item.getName(), e);
                    }
                });

        unsuccessfulLinks.forEach(System.out::println);
        LOGGER.info("YTS matches: {}", matchCount.get());
        LOGGER.info("YTS misses: {}", unsuccessfulLinks.size());
    }

    public void getRarbgMovies(List<Flix> movies) {
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream()
                .filter(item -> item.getName().contains("RARBG"))
                .forEach(item -> {
                    Matcher matcher = pattern.matcher(item.getName());
                    if (matcher.find()) {
                        String name = item.getName()
                                .substring(0, matcher.start())
                                .replace(".", " ")
                                .trim();
                        String year = item.getName()
                                .substring(matcher.start(), matcher.end(0));
                        if (!year.equals("1080")) {
                            item.setName(name);
                            item.setYear(Integer.parseInt(year));
                        }
                    }
                });
    }

    public void getPSAMovies(List<Flix> movies) {
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream()
                .filter(item -> item.getName().contains("PSA"))
                .forEach(item -> {
                    Matcher matcher = pattern.matcher(item.getName());
                    if (matcher.find()) {
                        String name = item.getName()
                                .substring(0, matcher.start())
                                .replace(".", " ")
                                .trim();
                        String year = item.getName()
                                .substring(matcher.start(), matcher.end(0));
                        if (!year.equals("1080")) {
                            item.setName(name);
                            item.setYear(Integer.parseInt(year));
                        }
                    }
                });
    }

    public void getMovies(List<Flix> movies) {
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream()
                .filter(item -> isNull(item.getImdbId()) &&
                        !(item.getName().contains("S0")) &&
                        !(item.getName().contains("RARBG")) &&
                        !(item.getName().contains("YTS")))
                .forEach(item -> {
                    Matcher matcher = pattern.matcher(item.getName());
                    if (matcher.find()) {
                        String name = item.getName()
                                .substring(0, matcher.start())
                                .replaceAll("[^A-Za-z0-9\\s]+", " ")
                                .trim();
                        String year = item.getName()
                                .substring(matcher.start(), matcher.end(0));
                        if (!year.equals("1080")) {
                            item.setName(name);
                            item.setYear(Integer.parseInt(year));
                        }
                    }
                });
    }

    private static String sanitiseName(String name) {
        if (name.startsWith("[")) {
            return name.replaceFirst("\\[(.*?)\\]", "").trim();
        }
        return name.trim();
    }

    private static String extractImdbIdFromYTS(final String link) {
        return link.replace("https://www.imdb.com/title/","")
                .replace("/","");
    }
}