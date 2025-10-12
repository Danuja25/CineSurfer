package org.danuja25.cinesurfer.crawler;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.ImdbSearchResult;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ImdbServiceException;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.RateLimitExceededException;
import org.danuja25.cinesurfer.handler.CastHandler;
import org.danuja25.cinesurfer.metrics.FlixMetrics;
import org.danuja25.cinesurfer.service.RateLimitingService;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import static java.util.Objects.isNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
public class ImdbCrawler {

    private static final String FLIX_PAGE = "https://www.imdb.com/title/";
    private static final Logger LOGGER = LoggerFactory.getLogger(ImdbCrawler.class);

    private final CastHandler castHandler;
    private final TagRepository tagRepository;
    private final RateLimitingService rateLimitingService;
    private final FlixMetrics flixMetrics;

    public ImdbCrawler(CastHandler castHandler, TagRepository tagRepository,
                       RateLimitingService rateLimitingService, FlixMetrics flixMetrics) {
        this.castHandler = castHandler;
        this.tagRepository = tagRepository;
        this.rateLimitingService = rateLimitingService;
        this.flixMetrics = flixMetrics;
    }

    /**
     * Find the IMDb id for the given flix by performing the same steps a user would
     * on the <a href="https://www.imdb.com/search/title/">IMDb advanced search</a> page,
     * but using HTTP requests and HTML parsing instead of a browser.
     * <ol>
     *     <li>Navigate to the search page with the flix name and year as query parameters.</li>
     *     <li>Select the search result whose title and year match the flix.</li>
     *     <li>Extract and return the IMDb id from the result link.</li>
     * </ol>
     *
     * @param flix flix whose IMDb id should be looked up
     * @return optional IMDb id if a matching result was found
     */
    @Cacheable(value = "imdb-search", key = "#flix.name + ':' + #flix.year")
    public Optional<String> findImdbId(Flix flix) {
        if (!rateLimitingService.tryConsume("imdb.com")) {
            throw new RateLimitExceededException("IMDb rate limit exceeded");
        }
        String year = String.valueOf(flix.getYear());
        var sample = flixMetrics.startImdbLookupTimer();
        try {
            String query = URLEncoder.encode(flix.getName(), StandardCharsets.UTF_8);
            String url = String.format(
                    "https://www.imdb.com/search/title/?title=%s&release_date=%s-01-01,%s-12-31",
                    query, year, year);
            LOGGER.debug("Searching IMDb for {} ({})", flix.getName(), year);
            Document doc = Jsoup.connect(url).get();
            for (Element item : doc.select("li.ipc-metadata-list-summary-item")) {
                String title = item.selectFirst("h3").text().replaceFirst("^\\d+\\.\\s*", "").replaceAll("[^a-zA-Z0-9 ]+","").trim();
                String resultYear = Objects.requireNonNull(item.selectFirst(".dli-title-metadata-item"))
                                        .text()
                                        .replaceAll("[^0-9]", "");
                if (title.equalsIgnoreCase(flix.getName()) && resultYear.equals(year)) {
                    Element link = item.selectFirst("a");
                    if (link != null) {
                        return Optional.of(extractImdbId(link.attr("href")));
                    }
                }
            }
        } catch (IOException e) {
            LOGGER.error("Failed to fetch IMDb data for {}", flix.getName(), e);
            throw new ImdbServiceException("IMDb service unavailable", e);
        } finally {
            flixMetrics.recordImdbLookup(sample);
        }
        return Optional.empty();
    }

    /**
     * Search IMDb for possible matches of the given flix and return the first {@code limit}
     * results. Each result contains the IMDb id, title, year and poster image url so that
     * the user can decide which one is correct.
     *
     * @param flix  flix to search for
     * @param limit maximum number of matches to return
     * @return list of search results
     */
    public List<ImdbSearchResult> searchImdb(Flix flix, int limit) {
        String year = String.valueOf(flix.getYear());
        List<ImdbSearchResult> results = new ArrayList<>();
        try {
            String query = URLEncoder.encode(flix.getName(), StandardCharsets.UTF_8);
            String url = String.format(
                    "https://www.imdb.com/search/title/?title=%s&release_date=%s-01-01,%s-12-31",
                    query, year, year);
            Document doc = Jsoup.connect(url).get();
            for (Element item : doc.select("div.ipc-metadata-list-summary-item")) {
                Element link = item.selectFirst("a");
                if (link == null) {
                    continue;
                }
                String imdbId = extractImdbId(link.attr("href"));
                String title = item.selectFirst("h3").text().replaceFirst("^\\d+\\.\\s*", "").trim();
                String resultYearStr = Optional.ofNullable(item.selectFirst(".dli-title-metadata-item"))
                                                .map(Element::text)
                                                .orElse("0")
                                                .replaceAll("[^0-9]", "");
                int resultYear = 0;
                try {
                    resultYear = Integer.parseInt(resultYearStr);
                } catch (NumberFormatException ignored) {
                }
                String poster = Optional.ofNullable(item.selectFirst("img"))
                                        .map(img -> img.attr("src"))
                                        .orElse(null);
                results.add(new ImdbSearchResult(imdbId, title, resultYear, poster));
                if (results.size() >= limit) {
                    break;
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return results;
    }

    /**
     * Convenience overload returning the first 10 results from IMDb.
     */
    public List<ImdbSearchResult> searchImdb(Flix flix) {
        return searchImdb(flix, 10);
    }

    /**
     * Populate cast and tag information for the given flix by scraping the
     * public IMDb title and keywords pages using simple HTTP requests and
     * HTML parsing. Any discovered {@link CastMemberEntity} and {@link Tag}
     * instances are persisted and linked to the supplied flix.
     *
     * @param flix flix whose cast and tags should be looked up
     */
    @Cacheable(value = "imdb-cast-tags", key = "#flix.imdbId", unless = "#flix.imdbId == null")
    public Flix fillCastAndTags(Flix flix) {
        if (flix == null || flix.getImdbId() == null || flix.getImdbId().isBlank()) {
            return flix;
        }

        // --- Cast members ---
        if (isNull(flix.getCast()) || flix.getCast().isEmpty()) {
            try {
                Document doc = Jsoup.connect(FLIX_PAGE + flix.getImdbId()).get();
                Set<CastMember> cast = new HashSet<>();
                for (Element actorLink : doc.select("a[data-testid=title-cast-item__actor]")) {
                    String name = actorLink.text();
                    String castId = extractCastId(actorLink.attr("href"));
                    if(isBlank(castId)) {
                        LOGGER.warn("Cast ID is blank for {}", flix.getName());
                        continue;
                    }
                    CastMember member = castHandler.getCastMember(castId);
                    if (member == null) {
                        member = new CastMember(name, castId, null, null, false);
                    }
                    if (member.isValid()) {
                        member.flixSet().add(flix);
                        cast.add(member);
                    } else {
                        LOGGER.warn("Cast member '{}' with castId {} failed validation for {}",
                                name, castId, flix.getName());
                    }
                }
                flix.setCast(cast);
            } catch (Exception e) {
                LOGGER.error("Unable to populate cast for {}", flix.getName(), e);
            }
        }

        // --- Tags ---
        if (isNull(flix.getTags()) || flix.getTags().isEmpty()) {
            try {
                Document tagDoc = Jsoup.connect(FLIX_PAGE + flix.getImdbId() + "/keywords/").get();
                Set<Tag> tags = new HashSet<>();
                for (Element tagElement : tagDoc.select("a.ipc-metadata-list-summary-item__t")) {
                    Tag tag = new Tag();
                    tag.setName(tagElement.text());
                    tag.setImdbCode(extractTagCode(tagElement.attr("href")));
                    tags.add(tag);
                }
                flix.setTags(tags);
            } catch (Exception e) {
                LOGGER.error("Unable to populate tags for {}", flix.getName(), e);
            }
        }
        return flix;
    }

    private static String extractImdbId(final String link) {
        String fullLink = link.startsWith("http") ? link : "https://www.imdb.com" + link;
        return fullLink.substring(0, fullLink.indexOf("/?ref")).replace("https://www.imdb.com/title/", "");
    }

    private static String extractCastId(final String link) {
        String filteredLink = link.replace("/name/", "");
        return filteredLink.substring(0, filteredLink.indexOf('/'));
    }

    private static String extractTagCode(final String link) {
        String filtered = link;
        if (filtered.contains("/search/keyword/?keywords=")) {
            filtered = filtered.replace("/search/keyword/?keywords=", "");
        } else if (filtered.contains("/search/title/?keywords=")) {
            filtered = filtered.replace("/search/title/?keywords=", "");
        }
        int end = filtered.indexOf('&');
        return end > -1 ? filtered.substring(0, end) : filtered;
    }
}
