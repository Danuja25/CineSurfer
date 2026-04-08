package org.danuja25.cinesurfer.llm.tools;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.danuja25.cinesurfer.llm.security.ChatInputSanitizer;
import org.danuja25.cinesurfer.llm.security.ChatSecurityConfig;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import net.dankito.readability4j.Readability4J;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

/**
 * Web tools for search and content extraction.
 * Annotated with Spring AI {@code @Tool} so the LLM can invoke them
 * autonomously during a chat conversation.
 * <p>
 * Security: {@code fetchAndExtract} validates URLs against SSRF attacks
 * (private IPs, non-HTTP schemes, optional domain allowlist).
 */
@Component
public class WebTools {

  private static final Logger LOGGER = LoggerFactory.getLogger(WebTools.class);

  private final WebClient.Builder http;
  private final ChatSecurityConfig securityConfig;
  private final Counter webSearchCounter;
  private final Counter fetchCounter;

  @Value("${external.brave.apiKey:}")
  String braveKey;

  public WebTools(WebClient.Builder http, ChatSecurityConfig securityConfig, MeterRegistry registry) {
    this.http = http;
    this.securityConfig = securityConfig;
    this.webSearchCounter = registry.counter("cinesurfer_llm_tool_calls_total", "tool", "webSearch");
    this.fetchCounter = registry.counter("cinesurfer_llm_tool_calls_total", "tool", "fetchAndExtract");
  }

  public record SearchHit(String title, String url, String snippet) {
  }

  public record SearchResult(List<SearchHit> hits) {
  }

  /**
   * Search the web for latest updates about movies, cast, or any topic.
   */
  @Tool(description = "Search the web using Brave Search API for latest news, updates, reviews, or any information about movies, actors, directors, or related topics. Use this after checking the local database to supplement with external information.")
  public String webSearch(
      @ToolParam(description = "The search query to look up on the web") String query) {
    webSearchCounter.increment();

    if (braveKey == null || braveKey.isBlank()) {
      return "Web search is not available (no API key configured).";
    }

    // Sanitize query input
    String sanitizedQuery = ChatInputSanitizer.sanitizeInput(query);

    Map<?, ?> res = http.build().get()
        .uri(uri -> uri
            .scheme("https").host("api.search.brave.com").path("/res/v1/web/search")
            .queryParam("q", sanitizedQuery).queryParam("count", 5).build())
        .header("X-Subscription-Token", braveKey)
        .retrieve()
        .bodyToMono(Map.class)
        .onErrorReturn(Map.of())
        .block();

    List<SearchHit> hits = Optional.ofNullable(res)
        .map(m -> (Map<String, Object>) m.get("web"))
        .map(web -> (List<Map<String, Object>>) web.get("results"))
        .orElse(List.of())
        .stream()
        .map(r -> new SearchHit(
            (String) r.getOrDefault("title", ""),
            (String) r.getOrDefault("url", ""),
            (String) r.getOrDefault("description", "")))
        .toList();

    if (hits.isEmpty()) {
      return "No web search results found for: " + query;
    }

    var sb = new StringBuilder("Web search results for '" + sanitizedQuery + "':\n");
    for (var hit : hits) {
      sb.append("- **").append(hit.title()).append("**\n")
          .append("  URL: ").append(hit.url()).append("\n")
          .append("  ").append(hit.snippet()).append("\n\n");
    }
    return sb.toString();
  }

  /**
   * Download a URL and extract clean article text for summarization.
   * <p>
   * SSRF protection: validates URLs against private/internal IPs, non-HTTP
   * schemes, and an optional domain allowlist before making the request.
   */
  @Tool(description = "Fetch and extract the main text content from a URL. Use this to read the full content of a web page found via web search.")
  public String fetchAndExtract(
      @ToolParam(description = "The full URL to fetch and extract text from") String url) {
    fetchCounter.increment();

    // SSRF protection — validate URL before fetching
    String validationError = ChatInputSanitizer.validateUrlForFetch(
            url, securityConfig.getAllowedFetchDomains());
    if (validationError != null) {
      LOGGER.warn("SSRF protection blocked URL fetch — reason: {}", validationError);
      return "Cannot fetch this URL: " + validationError;
    }

    // Log domain access for future restriction analysis
    try {
      String host = java.net.URI.create(url).getHost();
      LOGGER.info("LLM tool fetching domain: {}", host);
    } catch (Exception ignored) {
      // URL already validated above, this is a best-effort log
    }

    String html = http.build().get().uri(url)
        .retrieve()
        .bodyToMono(String.class)
        .onErrorReturn("")
        .block();

    if (html == null || html.isBlank())
      return "Could not fetch content from the requested URL.";

    Document doc = Jsoup.parse(html, url);
    Readability4J readability = new Readability4J(url, doc.html());
    var article = readability.parse();
    String title = Optional.ofNullable(article.getTitle()).orElse("");
    String text = Optional.ofNullable(article.getTextContent()).orElse("");
    String result = (title + "\n\n" + text).trim();
    // Truncate to avoid flooding the LLM context
    if (result.length() > 3000) {
      result = result.substring(0, 3000) + "\n... [truncated]";
    }
    return result;
  }
}
