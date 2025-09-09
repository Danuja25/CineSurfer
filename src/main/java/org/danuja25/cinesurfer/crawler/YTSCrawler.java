package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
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

    @Autowired
    final ImdbCrawler imdbCrawler;

    public YTSCrawler(ImdbCrawler imdbCrawler) {
        this.imdbCrawler = imdbCrawler;
    }

    public List<FlixEntity> fillYTSDetails(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        List<FlixEntity> unsuccessfulMovies = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();
        movies.forEach(movie -> updateYTSMovieDetails(unsuccessfulLinks, matchCount, movie));
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("YTS matches : " + matchCount.get());
        return unsuccessfulMovies;
    }

    private void updateYTSMovieDetails(List<String> unsuccessfulLinks, AtomicInteger matchCount, Flix movie) {
        try {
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
                    System.out.println(movie.getName() + " " + imdbLink);
                    matchCount.getAndIncrement();
                } else {
                    unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " No IMDb link");
                }
            } else {
                imdbCrawler.findImdbId(movie).ifPresentOrElse(
                        id -> {
                            movie.setImdbId(id);
                            imdbCrawler.fillCastAndTags(movie);
                        },
                        () -> unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " No match"));
            }
        } catch (Exception e) {
            unsuccessfulLinks.add(movie.getName() + " " + movie.getYear() + " Exception");
        }
    }

    public void getYTSMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        AtomicInteger matchCount = new AtomicInteger();
        movies.stream().filter(item -> item.getName().contains("YTS.")).forEach(item -> {
            try {
                String movieName = item.getName().substring(0, item.getName().indexOf('(')).trim();
                String year = item.getName().substring(item.getName().indexOf('('), item.getName().indexOf(')')).replace("(", "").trim();
                item.setName(movieName);
                item.setYear(Integer.parseInt(year));
                item.setType(MOVIE);
                updateYTSMovieDetails(unsuccessfulLinks, matchCount, item);
            } catch (Exception e) {
                System.out.println(item.getName());
            }
        });
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("YTS matches : " + matchCount.get());
        System.out.println("YTS misses : " + unsuccessfulLinks.size());
    }

    public void getRarbgMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream().filter(item -> item.getName().contains("RARBG")).forEach(item -> {
            Matcher matcher = pattern.matcher(item.getName());
            if (matcher.find()) {
                String name = item.getName().substring(0, matcher.start()).replace(".", " ").trim();
                String year = item.getName().substring(matcher.start(), matcher.end(0));
                if (!year.equals("1080")) {
                    item.setName(name);
                    item.setYear(Integer.parseInt(year));
                    imdbCrawler.findImdbId(item).ifPresentOrElse(
                            id -> {
                                item.setImdbId(id);
                                imdbCrawler.fillCastAndTags(item);
                            },
                            () -> unsuccessfulLinks.add(item.getName() + " " + item.getYear()));
                }
            }
        });
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("RARBG misses : " + unsuccessfulLinks.size());
    }

    public void getPSAMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream().filter(item -> item.getName().contains("PSA")).forEach(item -> {
            Matcher matcher = pattern.matcher(item.getName());
            if (matcher.find()) {
                String name = item.getName().substring(0, matcher.start()).replace(".", " ").trim();
                String year = item.getName().substring(matcher.start(), matcher.end(0));
                if (!year.equals("1080")) {
                    item.setName(name);
                    item.setYear(Integer.parseInt(year));
                    imdbCrawler.findImdbId(item).ifPresentOrElse(
                            id -> {
                                item.setImdbId(id);
                                imdbCrawler.fillCastAndTags(item);
                            },
                            () -> unsuccessfulLinks.add(item.getName() + " " + item.getYear()));
                }
            }
        });
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("PSA misses : " + unsuccessfulLinks.size());
    }

    public void getMovies(List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream().filter(item -> isNull(item.getImdbId()) && !(item.getName().contains("S0")) && !(item.getName().contains("RARBG")) && !(item.getName().contains("YTS"))).forEach(item -> {
            Matcher matcher = pattern.matcher(item.getName());
            if (matcher.find()) {
                String name = item.getName().substring(0, matcher.start()).replaceAll("[^A-Za-z0-9\\s]+", " ").trim();
                String year = item.getName().substring(matcher.start(), matcher.end(0));
                if (!year.equals("1080")) {
                    item.setName(name);
                    item.setYear(Integer.parseInt(year));
                    imdbCrawler.findImdbId(item).ifPresentOrElse(
                            id -> {
                                item.setImdbId(id);
                                imdbCrawler.fillCastAndTags(item);
                            },
                            () -> unsuccessfulLinks.add(item.getName() + " " + item.getYear()));
                }
            }
        });
        unsuccessfulLinks.forEach(System.out::println);
        System.out.println("Other movies misses : " + unsuccessfulLinks.size());
    }

    private static String sanitiseName(String name) {
        if (name.startsWith("[")) {
            return name.replaceFirst("\\[(.*?)\\]", "").trim();
        }
        return name.trim();
    }

    private static String extractImdbIdFromYTS(final String link) {
        return link.replace("https://www.imdb.com/title/","").replace("/","");
    }
}
