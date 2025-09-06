package org.danuja25.cinesurfer.web;

import org.danuja25.cinesurfer.handler.RelevancyHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RelevancyHandler relevancyHandler;

    @Autowired
    public RecommendationController(RelevancyHandler relevancyHandler) {
        this.relevancyHandler = relevancyHandler;
    }

    @GetMapping("/{flixId}/similar")
    public List<RelevancyHandler.RecommendationDto> similar(@PathVariable long flixId,
                                                            @RequestParam(defaultValue = "10") int limit,
                                                            @RequestParam(defaultValue = "0.3") double minScore) {
        return relevancyHandler.getRelevantFlixes(flixId, limit, minScore);
    }
}
