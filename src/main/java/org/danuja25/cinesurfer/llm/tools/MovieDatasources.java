package org.danuja25.cinesurfer.llm.tools;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import lombok.RequiredArgsConstructor;

/**
 * TMDb datasource tools for movie and person lookups.
 * 
 * TODO: Refactor to use LangChain4j @Tool annotations when tool calling is
 * needed.
 * Currently this class provides manual lookup methods.
 */
@Component
@RequiredArgsConstructor
public class MovieDatasources {

  private final WebClient.Builder http;
  @Value("${external.tmdb.apiKey:}")
  String tmdbKey;

  public record TmdbMovie(String id, String title, String overview, String releaseDate) {
  }

  public record TmdbPerson(String id, String name, String knownFor) {
  }

  /**
   * Lookup a movie by title using TMDb.
   */
  public TmdbMovie tmdbMovieByTitle(String title) {
    if (tmdbKey == null || tmdbKey.isBlank())
      return new TmdbMovie("", "", "", "");
    Map<String, Object> res = http.build().get()
        .uri(uri -> uri
            .scheme("https").host("api.themoviedb.org").path("/3/search/movie")
            .queryParam("api_key", tmdbKey).queryParam("query", title).build())
        .retrieve().bodyToMono(Map.class).onErrorReturn(Map.of()).block();

    Map<String, Object> first = ((List<Map<String, Object>>) res.getOrDefault("results", List.of()))
        .stream().findFirst().orElse(Map.of());

    return new TmdbMovie(
        String.valueOf(first.getOrDefault("id", "")),
        (String) first.getOrDefault("title", ""),
        (String) first.getOrDefault("overview", ""),
        (String) first.getOrDefault("release_date", ""));
  }

  /**
   * Lookup a person (cast/crew) by name using TMDb.
   */
  public TmdbPerson tmdbPersonByName(String name) {
    if (tmdbKey == null || tmdbKey.isBlank())
      return new TmdbPerson("", "", "");
    Map<String, Object> res = http.build().get()
        .uri(uri -> uri
            .scheme("https").host("api.themoviedb.org").path("/3/search/person")
            .queryParam("api_key", tmdbKey).queryParam("query", name).build())
        .retrieve().bodyToMono(Map.class).onErrorReturn(Map.of()).block();

    Map<String, Object> first = ((List<Map<String, Object>>) res.getOrDefault("results", List.of()))
        .stream().findFirst().orElse(Map.of());

    String known = ((List<Map<String, Object>>) first.getOrDefault("known_for", List.of()))
        .stream().map(m -> (String) m.getOrDefault("title", m.getOrDefault("name", "")))
        .filter(s -> s != null && !s.isBlank())
        .limit(3).collect(Collectors.joining(", "));

    return new TmdbPerson(
        String.valueOf(first.getOrDefault("id", "")),
        (String) first.getOrDefault("name", ""),
        known);
  }
}
