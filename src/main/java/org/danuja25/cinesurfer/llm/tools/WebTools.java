package org.danuja25.cinesurfer.llm.tools;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.tool.annotation.Parameter;
import org.springframework.ai.tool.annotation.Tool;
import net.dankito.readability4j.Readability4J;

@Component
@RequiredArgsConstructor
public class WebTools {

  private final WebClient.Builder http;
  @Value("${external.brave.apiKey:}") String braveKey;

  public record SearchHit(String title, String url, String snippet) {}
  public record SearchResult(List<SearchHit> hits) {}

  @Tool(description = "Search the web for latest updates about movies or cast. Returns up to 5 results.")
  public SearchResult webSearch(
      @Parameter(description = "Query like 'Dune Part Two cast news'") String query) {

    if (braveKey == null || braveKey.isBlank()) {
      return new SearchResult(List.of());
    }

    Map<?,?> res = http.build().get()
      .uri(uri -> uri
        .scheme("https").host("api.search.brave.com").path("/res/v1/web/search")
        .queryParam("q", query).queryParam("count", 5).build())
      .header("X-Subscription-Token", braveKey)
      .retrieve()
      .bodyToMono(Map.class)
      .onErrorReturn(Map.of())
      .block();

    List<SearchHit> hits = Optional.ofNullable(res)
      .map(m -> (Map<String,Object>) m.get("web"))
      .map(web -> (List<Map<String,Object>>) web.get("results"))
      .orElse(List.of())
      .stream()
      .map(r -> new SearchHit(
          (String) r.getOrDefault("title",""),
          (String) r.getOrDefault("url",""),
          (String) r.getOrDefault("description","")))
      .toList();

    return new SearchResult(hits);
  }

  @Tool(description = "Download a URL and extract clean article text for summarization.")
  public String fetchAndExtract(
      @Parameter(description = "Article URL") String url) {

    String html = http.build().get().uri(url)
      .retrieve()
      .bodyToMono(String.class)
      .onErrorReturn("")
      .block();

    if (html == null || html.isBlank()) return "";

    Document doc = Jsoup.parse(html, url);
    Readability4J readability = new Readability4J(url, doc.html());
    var article = readability.parse();
    String title = Optional.ofNullable(article.getTitle()).orElse("");
    String text = Optional.ofNullable(article.getTextContent()).orElse("");
    return (title + "\n\n" + text).trim();
  }
}
