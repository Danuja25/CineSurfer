package org.danuja25.cinesurfer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for the TMDB TV Series Details endpoint ({@code /tv/{series_id}}).
 * Only maps the fields relevant to next-episode tracking.
 *
 * @see <a href="https://developer.themoviedb.org/reference/tv-series-details">TMDB TV Details API</a>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TmdbTvDetailsResponse {

    private Long id;
    private String name;
    private String status;

    @JsonProperty("number_of_seasons")
    private Integer numberOfSeasons;

    @JsonProperty("number_of_episodes")
    private Integer numberOfEpisodes;

    @JsonProperty("next_episode_to_air")
    private Episode nextEpisodeToAir;

    @JsonProperty("last_episode_to_air")
    private Episode lastEpisodeToAir;

    /**
     * Represents a TV episode from the TMDB API response.
     * Used for both {@code next_episode_to_air} and {@code last_episode_to_air}.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Episode {
        private Long id;
        private String name;
        private String overview;

        @JsonProperty("air_date")
        private String airDate;

        @JsonProperty("episode_number")
        private Integer episodeNumber;

        @JsonProperty("season_number")
        private Integer seasonNumber;

        @JsonProperty("episode_type")
        private String episodeType;

        private Integer runtime;

        @JsonProperty("show_id")
        private Long showId;

        @JsonProperty("still_path")
        private String stillPath;

        @JsonProperty("vote_average")
        private Double voteAverage;

        @JsonProperty("vote_count")
        private Integer voteCount;

        @JsonProperty("production_code")
        private String productionCode;
    }
}
