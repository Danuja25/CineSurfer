package org.danuja25.cinesurfer.web;

import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.relevancy.MovieRelevancyService;
import org.danuja25.cinesurfer.service.FlixService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final FlixService flixService;
    private final MovieRelevancyService relevancyService;

    public RecommendationController(FlixService flixService, MovieRelevancyService relevancyService) {
        this.flixService = flixService;
        this.relevancyService = relevancyService;
    }

    @GetMapping("/{flixId}/similar")
    public List<RecommendationDto> similar(@PathVariable long flixId,
                                           @RequestParam(defaultValue = "10") int limit,
                                           @RequestParam(defaultValue = "0.3") double minScore,
                                           @RequestParam(name = "sym", defaultValue = "true") boolean sym) {
        List<Flix> all = flixService.getAllFlixes();
        Flix target = all.stream()
                .filter(f -> f.getId() == flixId)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return all.stream()
                .filter(f -> f.getId() != flixId)
                .map(f -> {
                    double score = sym ? relevancyService.calculateRelevancySymmetric(target, f)
                                        : relevancyService.calculateRelevancy(target, f);
                    return new RecommendationDto(f.getId(), f.getTitle(), score);
                })
                .filter(r -> r.score >= minScore)
                .sorted(Comparator.comparingDouble(RecommendationDto::score).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    public record RecommendationDto(long flixId, String title, double score) {}
}
