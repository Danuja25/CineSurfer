package org.danuja25.cinesurfer.web;

import org.danuja25.cinesurfer.datatransfer.RecommendationDto;
import org.danuja25.cinesurfer.service.RelevancyService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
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
    @GetMapping("/{flixId}/similar")
    public List<RecommendationDto> similar(@PathVariable long flixId,
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(defaultValue = "0.3") double minScore,
            @RequestParam(defaultValue = "false") boolean explain) {
        return relevancyService.getRelevantFlixes(flixId, limit, minScore, explain);
    }
}
