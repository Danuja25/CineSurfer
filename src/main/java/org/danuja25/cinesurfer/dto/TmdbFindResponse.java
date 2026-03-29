package org.danuja25.cinesurfer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for TMDB Find By ID API.
 * 
 * The Find API searches all media types using external identifiers (like IMDb
 * IDs)
 * and returns results categorized by media type.
 * 
 * @see <a href="https://developer.themoviedb.org/reference/find-by-id">TMDB
 *      Find API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TmdbFindResponse {

    @JsonProperty("movie_results")
    private List<MovieResult> movieResults;

    @JsonProperty("tv_results")
    private List<TvResult> tvResults;

    @JsonProperty("person_results")
    private List<PersonResult> personResults;

    @JsonProperty("tv_episode_results")
    private List<TvEpisodeResult> tvEpisodeResults;

    @JsonProperty("tv_season_results")
    private List<TvSeasonResult> tvSeasonResults;

    /**
     * Check if this response contains movie results
     */
    public boolean hasMovieResults() {
        return movieResults != null && !movieResults.isEmpty();
    }

    /**
     * Check if this response contains TV show results
     */
    public boolean hasTvResults() {
        return tvResults != null && !tvResults.isEmpty();
    }

    /**
     * Movie result from TMDB Find API
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class MovieResult {
        private Long id;
        private String title;
        private String overview;

        @JsonProperty("poster_path")
        private String posterPath;

        @JsonProperty("backdrop_path")
        private String backdropPath;

        @JsonProperty("release_date")
        private String releaseDate;

        @JsonProperty("vote_average")
        private Double voteAverage;

        @JsonProperty("vote_count")
        private Integer voteCount;

        private Double popularity;

        @JsonProperty("original_title")
        private String originalTitle;

        @JsonProperty("original_language")
        private String originalLanguage;

        private Boolean adult;

        @JsonProperty("genre_ids")
        private List<Integer> genreIds;
    }

    /**
     * TV show result from TMDB Find API
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TvResult {
        private Long id;
        private String name;
        private String overview;

        @JsonProperty("poster_path")
        private String posterPath;

        @JsonProperty("backdrop_path")
        private String backdropPath;

        @JsonProperty("first_air_date")
        private String firstAirDate;

        @JsonProperty("vote_average")
        private Double voteAverage;

        @JsonProperty("vote_count")
        private Integer voteCount;

        private Double popularity;

        @JsonProperty("original_name")
        private String originalName;

        @JsonProperty("original_language")
        private String originalLanguage;

        @JsonProperty("origin_country")
        private List<String> originCountry;

        @JsonProperty("genre_ids")
        private List<Integer> genreIds;
    }

    /**
     * Person result from TMDB Find API (included for completeness)
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PersonResult {
        private Long id;
        private String name;

        @JsonProperty("known_for_department")
        private String knownForDepartment;

        @JsonProperty("profile_path")
        private String profilePath;

        private Double popularity;
    }

    /**
     * TV episode result from TMDB Find API
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TvEpisodeResult {
        private Long id;
        private String name;
        private String overview;

        @JsonProperty("episode_number")
        private Integer episodeNumber;

        @JsonProperty("season_number")
        private Integer seasonNumber;

        @JsonProperty("air_date")
        private String airDate;

        @JsonProperty("show_id")
        private Long showId;

        @JsonProperty("still_path")
        private String stillPath;

        @JsonProperty("vote_average")
        private Double voteAverage;

        @JsonProperty("vote_count")
        private Integer voteCount;
    }

    /**
     * TV season result from TMDB Find API
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TvSeasonResult {
        private Long id;
        private String name;
        private String overview;

        @JsonProperty("season_number")
        private Integer seasonNumber;

        @JsonProperty("air_date")
        private String airDate;

        @JsonProperty("show_id")
        private Long showId;

        @JsonProperty("poster_path")
        private String posterPath;

        @JsonProperty("vote_average")
        private Double voteAverage;
    }
}
