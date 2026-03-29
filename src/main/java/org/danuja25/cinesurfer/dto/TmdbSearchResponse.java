package org.danuja25.cinesurfer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for TMDB Search API endpoints (/search/movie, /search/tv).
 *
 * @see <a href="https://developer.themoviedb.org/reference/search-movie">TMDB Search Movie API</a>
 * @see <a href="https://developer.themoviedb.org/reference/search-tv">TMDB Search TV API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TmdbSearchResponse {

    private int page;

    @JsonProperty("total_results")
    private int totalResults;

    @JsonProperty("total_pages")
    private int totalPages;

    private List<SearchResult> results;

    public boolean hasResults() {
        return results != null && !results.isEmpty();
    }

    /**
     * Unified search result that works for both movie and TV responses.
     * Movie results populate 'title' and 'release_date'.
     * TV results populate 'name' and 'first_air_date'.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SearchResult {
        private Long id;

        /** Movie title — populated for movie search results */
        private String title;

        /** TV series name — populated for TV search results */
        private String name;

        private String overview;

        @JsonProperty("poster_path")
        private String posterPath;

        @JsonProperty("backdrop_path")
        private String backdropPath;

        /** Movie release date (YYYY-MM-DD) */
        @JsonProperty("release_date")
        private String releaseDate;

        /** TV first air date (YYYY-MM-DD) */
        @JsonProperty("first_air_date")
        private String firstAirDate;

        @JsonProperty("vote_average")
        private Double voteAverage;

        @JsonProperty("vote_count")
        private Integer voteCount;

        private Double popularity;

        @JsonProperty("original_title")
        private String originalTitle;

        @JsonProperty("original_name")
        private String originalName;

        @JsonProperty("original_language")
        private String originalLanguage;

        @JsonProperty("genre_ids")
        private List<Integer> genreIds;

        private Boolean adult;

        @JsonProperty("media_type")
        private String mediaType;

        /**
         * Returns the display title (works for both movies and TV shows)
         */
        public String getDisplayTitle() {
            return title != null ? title : name;
        }

        /**
         * Returns the date string (works for both movies and TV shows)
         */
        public String getDateString() {
            return releaseDate != null ? releaseDate : firstAirDate;
        }

        /**
         * Extracts the year from the date string
         */
        public Integer getYear() {
            String date = getDateString();
            if (date != null && date.length() >= 4) {
                try {
                    return Integer.parseInt(date.substring(0, 4));
                } catch (NumberFormatException e) {
                    return null;
                }
            }
            return null;
        }
    }
}
