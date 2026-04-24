package org.danuja25.cinesurfer.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.danuja25.cinesurfer.datatransfer.RecommendationDto;
import org.danuja25.cinesurfer.service.RelevancyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
@Tag(name = "Recommendations", description = "AI-powered flix similarity recommendations")
public class RecommendationController {
    private final RelevancyService relevancyService;

    @Autowired
    public RecommendationController(RelevancyService relevancyService) {
        this.relevancyService = relevancyService;
    }

    /**
     * Get similar flixes for a given flix ID.
     *
     * @param flixId   The source flix ID
     * @param limit    Maximum number of recommendations (default: 10)
     * @param minScore Minimum relevancy score threshold (default: 0.3)
     * @param explain  If true, include AI-generated explanations for each
     *                 recommendation (default: false)
     * @return List of recommendations with optional explanations
     */
    @Operation(
            summary = "Get similar flixes",
            description = "Returns flixes similar to the given flix ID, ranked by relevancy score. "
                    + "Optionally includes AI-generated explanations for each recommendation.")
    @ApiResponse(responseCode = "200", description = "List of recommendations with relevancy scores")
    @GetMapping("/{flixId}/similar")
    public List<RecommendationDto> similar(
            @Parameter(description = "Source flix ID", example = "1")
            @PathVariable long flixId,
            @Parameter(description = "Maximum number of recommendations", example = "10")
            @RequestParam(defaultValue = "10") int limit,
            @Parameter(description = "Minimum relevancy score (0.0–1.0)", example = "0.3")
            @RequestParam(defaultValue = "0.3") double minScore,
            @Parameter(description = "Include AI-generated explanations", example = "false")
            @RequestParam(defaultValue = "false") boolean explain) {
        return relevancyService.getRelevantFlixes(flixId, limit, minScore, explain);
    }
}
