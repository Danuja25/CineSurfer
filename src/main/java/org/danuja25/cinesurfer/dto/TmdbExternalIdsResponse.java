package org.danuja25.cinesurfer.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response DTO for TMDB External IDs endpoint (/movie/{id}/external_ids, /tv/{id}/external_ids).
 * Contains external identifiers such as IMDb ID, TVDB ID, etc.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class TmdbExternalIdsResponse {

    private Long id;

    @JsonProperty("imdb_id")
    private String imdbId;

    @JsonProperty("tvdb_id")
    private Integer tvdbId;

    @JsonProperty("wikidata_id")
    private String wikidataId;

    @JsonProperty("facebook_id")
    private String facebookId;

    @JsonProperty("instagram_id")
    private String instagramId;

    @JsonProperty("twitter_id")
    private String twitterId;

    public boolean hasImdbId() {
        return imdbId != null && !imdbId.isBlank();
    }
}
