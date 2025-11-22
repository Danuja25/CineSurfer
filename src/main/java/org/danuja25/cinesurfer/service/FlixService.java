package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.crawler.ImdbCrawler;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixImdbSearch;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ProcessingException;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.danuja25.cinesurfer.handler.FlixHandler;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class FlixService {
    private static final Logger LOGGER = LoggerFactory.getLogger(FlixService.class);
    private final ImdbCrawler imdbCrawler;
    private final FlixHandler flixHandler;
    private final CastHandler castHandler;

    public FlixService(ImdbCrawler imdbCrawler, FlixHandler flixHandler, CastHandler castHandler) {
        this.imdbCrawler = imdbCrawler;
        this.flixHandler = flixHandler;
        this.castHandler = castHandler;
    }

    public List<Flix> search(final FlixSearchParams params) {
        return flixHandler.getFlixes(params);
    }

    public Optional<Flix> getFlix(long id) {
        return flixHandler.getFlix(id);
    }

    public Page<Flix> getAllFlixes(Pageable pageable) {
        return flixHandler.getAllFlixes(pageable);
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixHandler.getAllFlixEntities();
    }

    public Stream<Flix> streamAllFlixes() {
        return flixHandler.streamAllFlixes();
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

    public Flix createFlix(FlixDto flixDto) {
        Flix flix = mapDtoToFlix(flixDto);
        return flixHandler.addFlix(flix);
    }

    public Flix updateFlix(long id, FlixDto flixDto) {
        Flix flix = mapDtoToFlix(flixDto);
        return flixHandler.updateFlix(id, flix)
                .orElseThrow(() -> new ProcessingException("Flix not found", null));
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
        LOGGER.info("Total: {}", flixes.size());
        LOGGER.info("Unsuccessful: {}", unsuccessful.size());
        unsuccessful.forEach(LOGGER::info);
    }

    /**
     * For each flix that already has an IMDb id, look up the cast members and
     * tags from IMDb and persist the updated flix.
     */
    public void populateCastAndTags() {
        List<Flix> flixes = flixHandler.streamAllFlixes().collect(Collectors.toList());
        flixes.stream()
                .filter(flix -> nonNull(flix.getImdbId()) && !flix.getImdbId().isBlank())
                .filter(flix -> flix.getCast().isEmpty() || flix.getTags().isEmpty())
                .forEach(imdbCrawler::fillCastAndTags);
        flixHandler.saveAll(flixes);
    }

    public void getSeries(List<Flix> movies) {
        Pattern pattern = Pattern.compile("\\d{4}");
        movies.stream().filter(item -> isNull(item.getImdbId()) && !(item.getName().contains("YTS"))).forEach(item -> {
            if (item.getPath().indexOf("Season") > 0) {
                String filteredName = item.getPath()
                        .substring((item.getPath().indexOf("\\") + 1), item.getPath().indexOf("Season"))
                        .replace(".", " ").trim();
                item.setName(filteredName);
            }
            if (item.getPath().indexOf("S0") > 0) {
                String filteredName = item.getPath()
                        .substring((item.getPath().indexOf("\\") + 1), item.getPath().indexOf("S0")).replace(".", " ")
                        .trim();
                item.setName(filteredName);
            }
            Matcher matcher = pattern.matcher(item.getName());
            if (matcher.find()) {
                String name = item.getName().substring(0, matcher.start()).replaceAll("[^A-Za-z0-9\\s]+", " ").trim();
                String year = item.getName().substring(matcher.start(), matcher.end(0));
                if (!year.equals("1080")) {
                    item.setName(name);
                    item.setYear(Integer.parseInt(year));
                }
            }
        });
    }

    private Flix mapDtoToFlix(FlixDto dto) {
        Flix flix = new Flix();
        flix.setName(dto.getName());
        if (dto.getYear() != null) {
            flix.setYear(dto.getYear());
        }
        if (dto.getType() != null) {
            flix.setType(FlixType.valueOf(dto.getType()));
        }
        if (dto.getSizeInGB() != null) {
            flix.setSize(dto.getSizeInGB());
        }
        return flix;
    }
}
