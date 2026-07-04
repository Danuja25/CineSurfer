package org.danuja25.cinesurfer.llm.tools;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagEntity;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * Spring AI tool methods that let the LLM query the local movie database.
 * These methods are automatically discovered by Spring AI's ChatClient
 * when registered via {@code .tools(movieTools)}.
 */
@Component
@RequiredArgsConstructor
public class MovieTools {

    private final FlixRepository flixRepository;
    private final CastMemberRepository castMemberRepository;

    @Tool(description = "Search for movies in the local database by name. Returns a list of matching movies with their title, year, rating, type, and tags.")
    @Transactional(readOnly = true)
    public String searchMovies(
            @ToolParam(description = "The movie name or partial name to search for") String query) {

        var ids = flixRepository.pageIdsByName(query, PageRequest.of(0, 10));
        if (ids.isEmpty()) {
            return "No movies found matching '" + query + "' in the database.";
        }

        List<FlixEntity> movies = flixRepository.findByIdIn(ids.getContent());
        var sb = new StringBuilder("Found " + movies.size() + " movie(s):\n");
        for (var m : movies) {
            sb.append("- Title: ").append(m.getTitle() != null ? m.getTitle() : m.getName())
                    .append(" | Year: ").append(m.getYear())
                    .append(" | Rating: ").append(m.getRating())
                    .append(" | Type: ").append(m.getType())
                    .append("\n");
        }
        return sb.toString();
    }

    private static final long MAX_MOVIE_ID = 10_000_000L;

    @Tool(description = "Get detailed information about a specific movie by its database ID, including cast members and tags/genres.")
    @Transactional(readOnly = true)
    public String getMovieDetails(
            @ToolParam(description = "The numeric database ID of the movie") long movieId) {

        if (movieId <= 0 || movieId > MAX_MOVIE_ID) {
            return "Invalid movie ID. Please use a valid movie identifier.";
        }

        return flixRepository.findDetailedById(movieId)
                .map(this::formatFlixDetail)
                .orElse("No movie found with that ID");
    }

    @Tool(description = "Search for cast members (actors, directors) in the local database by name.")
    @Transactional(readOnly = true)
    public String searchCast(
            @ToolParam(description = "The cast member name or partial name to search for") String name) {

        var page = castMemberRepository.findByNameContainingIgnoreCase(name, PageRequest.of(0, 10));
        if (page.isEmpty()) {
            return "No cast members found matching '" + name + "'.";
        }

        var sb = new StringBuilder("Found " + page.getTotalElements() + " cast member(s):\n");
        for (var c : page.getContent()) {
            sb.append("- ").append(c.getName())
                    .append(" (IMDB: ").append(c.getImdbId()).append(")")
                    .append(c.isFavourite() ? " ⭐ Favourite" : "")
                    .append("\n");
        }
        return sb.toString();
    }

    @Tool(description = "Get detailed information about a cast member by their IMDB ID, including their filmography from the local database.")
    @Transactional(readOnly = true)
    public String getCastMemberDetails(
            @ToolParam(description = "The IMDB ID of the cast member (e.g., 'nm0000138')") String imdbId) {

        CastMemberEntity member = castMemberRepository.findDetailedByImdbId(imdbId);
        if (member == null) {
            return "No cast member found with IMDB ID " + imdbId;
        }

        var sb = new StringBuilder();
        sb.append("Name: ").append(member.getName()).append("\n");
        sb.append("IMDB ID: ").append(member.getImdbId()).append("\n");
        sb.append("Favourite: ").append(member.isFavourite() ? "Yes" : "No").append("\n");

        Set<FlixEntity> flixes = member.getFlixSet().stream().map(fce -> fce.getFlix()).collect(Collectors.toSet());
        if (flixes != null && !flixes.isEmpty()) {
            sb.append("Movies in database (").append(flixes.size()).append("):\n");
            for (var f : flixes) {
                sb.append("  - ").append(f.getTitle() != null ? f.getTitle() : f.getName())
                        .append(" (").append(f.getYear()).append(")")
                        .append(" Rating: ").append(f.getRating())
                        .append("\n");
            }
        } else {
            sb.append("No movies found in database for this cast member.\n");
        }
        return sb.toString();
    }

    private String formatFlixDetail(FlixEntity m) {
        var sb = new StringBuilder();
        sb.append("Title: ").append(m.getTitle() != null ? m.getTitle() : m.getName()).append("\n");
        sb.append("Year: ").append(m.getYear()).append("\n");
        sb.append("Type: ").append(m.getType()).append("\n");
        sb.append("Rating: ").append(m.getRating()).append("\n");
        sb.append("IMDB ID: ").append(m.getImdbId() != null ? m.getImdbId() : "N/A").append("\n");

        if (m.getCastMappings() != null) {
            String movieCastStr = m.getCastMappings().stream().map(c -> c.getCastMember().getName()).collect(Collectors.joining(", "));
            sb.append("Cast: ").append(movieCastStr).append("\n");
        }

        Set<TagEntity> tags = m.getTags();
        if (tags != null && !tags.isEmpty()) {
            sb.append("Genres/Tags: ").append(
                    tags.stream().map(TagEntity::getName)
                            .collect(Collectors.joining(", ")))
                    .append("\n");
        }

        return sb.toString();
    }
}
