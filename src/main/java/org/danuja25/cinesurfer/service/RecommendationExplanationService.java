package org.danuja25.cinesurfer.service;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Tag;
import org.danuja25.cinesurfer.datatransfer.recommendation.HighRelevancyScore;
import org.danuja25.cinesurfer.datatransfer.recommendation.RecommendationReason;
import org.danuja25.cinesurfer.datatransfer.recommendation.SharedCast;
import org.danuja25.cinesurfer.datatransfer.recommendation.SharedTags;
import org.danuja25.cinesurfer.datatransfer.recommendation.ThematicSimilarity;
import org.danuja25.cinesurfer.llm.provider.LlmProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service for generating AI-powered explanations for movie recommendations.
 * Falls back to heuristic-based explanations when LLM is unavailable.
 */
@Service
public class RecommendationExplanationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(RecommendationExplanationService.class);

    private final LlmProvider llmProvider;
    private final boolean aiExplanationsEnabled;

    private static final String SYSTEM_PROMPT = """
            You are a movie recommendation expert. Analyze why two movies/TV shows are similar based on their metadata.
            Return your analysis as a JSON object with the following structure:
            {
                "themes": ["theme1", "theme2"],
                "explanation": "A brief natural language explanation of the thematic connection"
            }
            Focus on narrative themes, visual style, genre conventions, and storytelling approach.
            Be concise but insightful.
            """;

    public RecommendationExplanationService(
            LlmProvider llmProvider,
            @Value("${cinesurfer.recommendations.ai-explanations-enabled:false}") boolean aiExplanationsEnabled) {
        this.llmProvider = llmProvider;
        this.aiExplanationsEnabled = aiExplanationsEnabled;
    }

    /**
     * Generate explanations for why a flix was recommended.
     * Uses AI if enabled, otherwise falls back to heuristic-based explanations.
     *
     * @param source      The source flix (what the user was looking at)
     * @param recommended The recommended flix
     * @param score       The relevancy score
     * @return List of recommendation reasons
     */
    public List<RecommendationReason> explainRecommendation(Flix source, Flix recommended, double score) {
        List<RecommendationReason> reasons = new ArrayList<>();

        // Always add heuristic-based reasons
        reasons.addAll(generateHeuristicReasons(source, recommended, score));

        // Add AI-generated thematic analysis if enabled and not rate-limited
        if (aiExplanationsEnabled && llmProvider.isEnabled() && !llmProvider.isDailyRateLimitPaused()) {
            ThematicSimilarity thematicReason = generateAiThematicAnalysis(source, recommended);
            if (thematicReason != null) {
                reasons.add(thematicReason);
            }
        }

        return reasons;
    }

    /**
     * Generate heuristic-based reasons without using AI.
     */
    private List<RecommendationReason> generateHeuristicReasons(Flix source, Flix recommended, double score) {
        List<RecommendationReason> reasons = new ArrayList<>();

        // Check for shared tags
        List<String> sharedTags = findSharedTags(source, recommended);
        if (!sharedTags.isEmpty()) {
            double tagSimilarity = (double) sharedTags.size() /
                    Math.max(1, Math.max(getTagCount(source), getTagCount(recommended)));
            reasons.add(new SharedTags(sharedTags, Math.min(1.0, tagSimilarity)));
        }

        // Check for shared cast
        List<String> sharedCast = findSharedCast(source, recommended);
        if (!sharedCast.isEmpty()) {
            reasons.add(new SharedCast(sharedCast));
        }

        // Always add the relevancy score as a reason if significant
        if (score >= 0.5) {
            reasons.add(new HighRelevancyScore(score,
                    String.format("Strong %.0f%% similarity based on content analysis", score * 100)));
        } else if (score >= 0.3 && reasons.isEmpty()) {
            // Only add moderate score if we have no other reasons
            reasons.add(new HighRelevancyScore(score,
                    String.format("Moderate %.0f%% similarity", score * 100)));
        }

        return reasons;
    }

    /**
     * Generate AI-powered thematic analysis.
     */
    private ThematicSimilarity generateAiThematicAnalysis(Flix source, Flix recommended) {
        try {
            String userPrompt = buildThematicAnalysisPrompt(source, recommended);
            ThematicAnalysisResponse response = llmProvider.generateStructuredOutput(
                    SYSTEM_PROMPT, userPrompt, ThematicAnalysisResponse.class);

            if (response != null && response.explanation != null) {
                return new ThematicSimilarity(
                        response.themes != null ? response.themes : List.of(),
                        response.explanation);
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to generate AI thematic analysis for {} -> {}",
                    source.getName(), recommended.getName(), e);
        }
        return null;
    }

    private String buildThematicAnalysisPrompt(Flix source, Flix recommended) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Compare these two titles and explain their thematic connection:\n\n");

        prompt.append("Title 1: ").append(source.getName());
        if (source.getYear() > 0) {
            prompt.append(" (").append(source.getYear()).append(")");
        }
        prompt.append("\n");
        if (source.getTags() != null && !source.getTags().isEmpty()) {
            prompt.append("Genres/Tags: ")
                    .append(source.getTags().stream().map(Tag::name).collect(Collectors.joining(", ")))
                    .append("\n");
        }

        prompt.append("\nTitle 2: ").append(recommended.getName());
        if (recommended.getYear() > 0) {
            prompt.append(" (").append(recommended.getYear()).append(")");
        }
        prompt.append("\n");
        if (recommended.getTags() != null && !recommended.getTags().isEmpty()) {
            prompt.append("Genres/Tags: ")
                    .append(recommended.getTags().stream().map(Tag::name).collect(Collectors.joining(", ")))
                    .append("\n");
        }

        return prompt.toString();
    }

    private List<String> findSharedTags(Flix source, Flix recommended) {
        Set<Tag> sourceTags = source.getTags();
        Set<Tag> recommendedTags = recommended.getTags();

        if (sourceTags == null || recommendedTags == null) {
            return List.of();
        }

        Set<String> sourceTagNames = sourceTags.stream()
                .map(Tag::name)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());

        return recommendedTags.stream()
                .map(Tag::name)
                .filter(name -> sourceTagNames.contains(name.toLowerCase()))
                .limit(5) // Limit to top 5 shared tags
                .toList();
    }

    private List<String> findSharedCast(Flix source, Flix recommended) {
        List<CastMember> sourceCast = source.getCast();
        List<CastMember> recommendedCast = recommended.getCast();

        if (sourceCast == null || recommendedCast == null) {
            return List.of();
        }

        Set<String> sourceCastIds = sourceCast.stream()
                .filter(CastMember::isValid)
                .map(CastMember::imdbId)
                .collect(Collectors.toSet());

        return recommendedCast.stream()
                .filter(CastMember::isValid)
                .filter(cm -> sourceCastIds.contains(cm.imdbId()))
                .map(CastMember::name)
                .limit(3) // Limit to top 3 shared cast
                .toList();
    }

    private int getTagCount(Flix flix) {
        return flix.getTags() != null ? flix.getTags().size() : 0;
    }

    /**
     * Internal DTO for parsing LLM thematic analysis response.
     */
    private record ThematicAnalysisResponse(
            @JsonProperty("themes") List<String> themes,
            @JsonProperty("explanation") String explanation) {
    }
}
