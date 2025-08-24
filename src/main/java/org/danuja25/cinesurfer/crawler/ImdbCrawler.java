package org.danuja25.cinesurfer.crawler;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.ImdbSearchResult;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Wait;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Service
public class ImdbCrawler {
    private static final String SEARCH_PAGE = "https://www.imdb.com/search/title/?ref_=fn_asr_tt";
    private static final String FLIX_PAGE = "https://www.imdb.com/title/";
    public static final int TIMEOUT_SECONDS = 30;
    @Autowired
    private final CastMemberRepository castMemberRepository;
    @Autowired
    private final TagRepository tagRepository;

    public ImdbCrawler(CastMemberRepository castMemberRepository, TagRepository tagRepository) {
        this.castMemberRepository = castMemberRepository;
        this.tagRepository = tagRepository;
    }

    public static void main(String[] args) {
        WebDriver driver = CSWebDriver.getInstance().driver;
        Flix flix = new Flix();
        flix.setName("Through My Window Across The Sea");
        flix.setYear(2023);
//        searchMovies(driver, List.of(flix));
//        flix.setImdbId("tt21245882");
//        fillCastDetails(driver, flix);
    }

    public void searchMovies(WebDriver driver, List<Flix> movies) {
        List<String> unsuccessfulLinks = new ArrayList<>();
        movies.forEach(movie -> fillImdbDetails(driver, unsuccessfulLinks, movie, true));
        unsuccessfulLinks.forEach(System.out::println);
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
    public Optional<String> findImdbId(Flix flix) {
        String year = String.valueOf(flix.getYear());
        try {
            String query = URLEncoder.encode(flix.getName(), StandardCharsets.UTF_8);
            String url = String.format(
                    "https://www.imdb.com/search/title/?title=%s&release_date=%s-01-01,%s-12-31",
                    query, year, year);
            System.out.println("Searching for " + url);
            Document doc = Jsoup.connect(url).get();
            for (Element item : doc.select("li.ipc-metadata-list-summary-item")) {
                String title = item.selectFirst("h3").text().replaceFirst("^\\d+\\.\\s*", "").replaceAll("[^a-zA-Z0-9]+","").trim();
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
        } catch (Exception e) {
            e.printStackTrace();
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

    public void fillImdbDetails(WebDriver driver, List<String> unsuccessfulLinks, Flix flix, boolean isSeries) {
        driver.get(SEARCH_PAGE);
        Wait<WebDriver> searchWait = new WebDriverWait(driver, Duration.ofSeconds(60));
//        searchWait.until(d -> d.findElement(By.xpath("//*[@id=\"__next\"]/div/div/div[2]/div/button[2]")));
//        driver.findElement(By.xpath("//*[@id=\"__next\"]/div/div/div[2]/div/button[2]")).click();
        try {
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(TIMEOUT_SECONDS));
            driver.findElement(By.xpath("//*[@data-testid=\"accordion-item-titleNameAccordion\"]")).click();
            searchWait.until(d -> ExpectedConditions.elementToBeClickable(By.xpath("//*[@data-testid=\"accordion-item-titleTypeAccordion\"]")));
            driver.findElement(By.xpath("//*[@data-testid=\"accordion-item-titleTypeAccordion\"]")).click();
            searchWait.until(d -> ExpectedConditions.elementToBeClickable(By.xpath("//*[@data-testid=\"accordion-item-releaseDateAccordion\"]")));
            driver.findElement(By.xpath("//*[@data-testid=\"accordion-item-releaseDateAccordion\"]")).click();
//            searchWait.until(d -> ExpectedConditions.elementToBeClickable(By.xpath("//*[@data-testid=\"accordion-item-runtimeAccordion\"]")));
//            driver.findElement(By.xpath("//*[@data-testid=\"accordion-item-runtimeAccordion\"]")).click();
//            searchWait.until(d -> ExpectedConditions.elementToBeClickable(By.xpath("//*[@data-testid=\"accordion-item-adultTitlesAccordion\"]")));
//            driver.findElement(By.xpath("//*[@data-testid=\"accordion-item-adultTitlesAccordion\"]")).click();

            if (isSeries) {
                fillSeriesDetails(driver, flix);
            } else {
                fillMovieDetails(driver, flix);
            }
            Wait<WebDriver> wait = new WebDriverWait(driver, Duration.ofSeconds(30));
            driver.findElement(By.xpath("//*[@data-testid=\"adv-search-get-results\"]"))
                  .click();
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(TIMEOUT_SECONDS));
            Optional<WebElement> match = driver.findElements(By.className("ipc-metadata-list-summary-item"))
                                               .stream()
                                               .filter(item -> {
                                                   String title = item.findElement(By.tagName("h3"))
                                                                      .getText()
                                                                      .replace(":", "")
                                                                      .replace("-", "")
                                                                      .replaceAll("[^a-zA-Z\\s]", "")
                                                                      .trim();
                                                   String year = item.findElements(By.className("dli-title-metadata-item"))
                                                                     .stream()
                                                                     .map(WebElement::getText)
                                                                     .map(yearData -> yearData.replace("(", "")
                                                                                              .replace(")", ""))
                                                                     .findFirst()
                                                                     .orElse("");
                                                   if (isSeries) {
                                                       year = year.contains("–") ? year.substring(0,
                                                               year.indexOf("–")) : year;
                                                   }
                                                   return title.equalsIgnoreCase(flix.getName()) &&
                                                           year.equals(String.valueOf(flix.getYear()));
                                               })
                                               .findFirst();
            if (match.isPresent()) {
                String imdbLink = match.get()
                                       .findElement(By.tagName("a"))
                                       .getAttribute("href");
                flix.setImdbId(extractImdbId(imdbLink));
                fillSecondaryDetails(driver, flix);
                System.out.println(flix.getName() + " " + imdbLink);
            } else {
                unsuccessfulLinks.add(flix.getName() + " " + flix.getYear() + " No match");
            }
        } catch (Exception e) {
            e.printStackTrace();
            unsuccessfulLinks.add(flix.getName() + " " + flix.getYear() + " Exception");
        }
    }

    private static void fillMovieDetails(WebDriver driver, Flix movie) {
        driver.findElement(By.xpath("//*[@data-testid=\"test-titlename\"]"))
              .sendKeys(movie.getName());
        driver.findElement(By.xpath("//*[@data-testid=\"releaseYearMonth-start\"]"))
              .sendKeys(String.valueOf(movie.getYear()));
        driver.findElement(By.xpath("//*[@data-testid=\"releaseYearMonth-end\"]"))
              .sendKeys(String.valueOf(movie.getYear()));
//        driver.findElement(By.xpath("//*[@data-testid=\"runtime-min\"]"))
//              .sendKeys("60");
//        driver.findElement(By.xpath("//*[@id=\"include-adult-titles\"]"))
//              .click();
    }

    private static void fillSeriesDetails(WebDriver driver, Flix series) {
        driver.findElement(By.xpath("//*[@data-testid=\"test-titlename\"]"))
              .sendKeys(series.getName());
        driver.findElement(By.xpath("//*[@id=\"accordion-item-titleTypeAccordion\"]/div/section/button[2]"))//*[@id="accordion-item-titleTypeAccordion"]/div/section/button[2]
              .click();
        driver.findElement(By.xpath("//*[@id=\"accordion-item-titleTypeAccordion\"]/div/section/button[5]"))
              .click();
        driver.findElement(By.xpath("//*[@data-testid=\"releaseYearMonth-start\"]"))
              .sendKeys(String.valueOf(series.getYear()));
    }

    public void fillSecondaryDetails(WebDriver driver, Flix movie) {
        if(true) return;
        fillCastDetails(driver, movie);
        fillTagDetails(driver, movie);
    }

    /**
     * Populate cast and tag information for the given flix by scraping the
     * public IMDb title and keywords pages using simple HTTP requests and
     * HTML parsing. Any discovered {@link CastMemberEntity} and {@link Tag}
     * instances are persisted and linked to the supplied flix.
     *
     * @param flix flix whose cast and tags should be looked up
     */
    public void fillCastAndTags(Flix flix) {
        if (flix == null || flix.getImdbId() == null || flix.getImdbId().isBlank()) {
            return;
        }

        // --- Cast members ---
        if (isNull(flix.getCast()) || flix.getCast().isEmpty()) {
            try {
                Document doc = Jsoup.connect(FLIX_PAGE + flix.getImdbId()).get();
                Set<CastMemberEntity> cast = new HashSet<>();
                for (Element actorLink : doc.select("a[data-testid=title-cast-item__actor]")) {
                    String name = actorLink.text();
                    String castId = extractCastId(actorLink.attr("href"));
                    CastMemberEntity entity = castMemberRepository.findByImdbId(castId);
                    if (entity == null) {
                        entity = new CastMemberEntity();
                        entity.setName(name);
                        entity.setImdbId(castId);
                        castMemberRepository.save(entity);
                    }
                    cast.add(entity);
                }
                System.out.println("Cast set for " + flix.getName());
                flix.setCast(cast);
            } catch (Exception e) {
                e.printStackTrace();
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
                    tagRepository.save(tag);
                    tags.add(tag);
                }
                flix.setTags(tags);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void fillCastDetails(WebDriver driver, Flix movie) {
        Set<CastMemberEntity> cast = new HashSet<>();
        driver.get(FLIX_PAGE.concat(movie.getImdbId()));
        Wait<WebDriver> wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.until(d -> d.findElements(By.className("lister-item-header")));
        try {
            String title = driver.findElements(By.cssSelector("[data-testid='hero__pageTitle']"))
                                 .get(0)
                                 .getText();
            movie.setTitle(title);
            driver.findElements(By.cssSelector("[data-testid='title-cast-item__actor']"))
                  .forEach(webElement -> {
                      CastMemberEntity castMemberEntity = new CastMemberEntity();
                      castMemberEntity.setName(webElement.getText());
                      castMemberEntity.setImdbId(extractCastId(webElement.getAttribute("href")));
                      cast.add(castMemberEntity);
                      castMemberRepository.save(castMemberEntity);
                  });
            movie.setCast(cast);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void fillTagDetails(WebDriver driver, Flix movie) {
        Set<Tag> tags = new HashSet<>();
        driver.get(FLIX_PAGE.concat(movie.getImdbId()).concat("/keywords"));
        Wait<WebDriver> wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.until(d -> d.findElements(By.className("ipc-metadata-list-summary-item__t")));
        try {
            wait.until(d -> ExpectedConditions.elementToBeClickable(By.className("ipc-see-more__button")));
            WebElement seeMoreButton = driver.findElement(By.className("ipc-see-more__button"));
            if (nonNull(seeMoreButton)) {
                seeMoreButton.click();
                driver.manage()
                      .timeouts()
                      .pageLoadTimeout(Duration.ofSeconds(TIMEOUT_SECONDS));
            }

        } catch (WebDriverException e) {
        }
        try {
            driver.findElements(By.className("ipc-metadata-list-summary-item__t"))
                  .forEach(webElement -> {
                      Tag tag = new Tag();
                      tag.setName(webElement.getText());
                      tag.setImdbCode(extractTagCode(webElement.getAttribute("href")));
                      tagRepository.save(tag);
                      tags.add(tag);
                  });
            movie.setTags(tags);
        } catch (Exception e) {
            e.printStackTrace();
        }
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
