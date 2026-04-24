package org.danuja25.cinesurfer.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Lightweight response DTO returned by the next-episodes endpoint for each TV show.
 * Contains the show's next episode air date information from TMDB.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NextEpisodeInfo {

    /** Internal CineSurfer flix ID */
    private long flixId;

    /** Show name from the local database */
    private String showName;

    /** Show IMDb ID */
    private String imdbId;

    /** Series status from TMDB (e.g., "Returning Series", "Ended", "Canceled") */
    private String status;

    /** Total number of seasons */
    private Integer totalSeasons;

    /** Total number of episodes */
    private Integer totalEpisodes;

    // --- Next episode fields (null if no upcoming episode) ---

    /** Name of the next episode */
    private String nextEpisodeName;

    /** Air date of the next episode (YYYY-MM-DD) */
    private String nextEpisodeAirDate;

    /** Season number of the next episode */
    private Integer nextEpisodeSeasonNumber;

    /** Episode number within its season */
    private Integer nextEpisodeNumber;

    /** Type of episode (e.g., "standard", "finale") */
    private String nextEpisodeType;

    // --- Last episode fields (for context when no next episode) ---

    /** Name of the last aired episode */
    private String lastEpisodeName;

    /** Air date of the last aired episode (YYYY-MM-DD) */
    private String lastEpisodeAirDate;
}
