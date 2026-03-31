package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.RecommendationDto;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RelevancyService {

    private final RelevancyRepository relevancyRepository;
    private final FlixRepository flixRepository;
    private final RecommendationExplanationService explanationService;
    private final FlixMapper flixMapper;

    public RelevancyService(RelevancyRepository relevancyRepository,
            FlixRepository flixRepository,
            RecommendationExplanationService explanationService) {
        this.relevancyRepository = relevancyRepository;
        this.flixRepository = flixRepository;
        this.explanationService = explanationService;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<RecommendationDto> getRelevantFlixes(long flixId, int limit, double minScore) {
        return getRelevantFlixes(flixId, limit, minScore, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.READ_COMMITTED)
    public List<RecommendationDto> getRelevantFlixes(long flixId, int limit, double minScore,
            boolean includeExplanations) {
        var relevancies = relevancyRepository.findByFirst_IdOrderByScoreDesc(flixId, Limit.of(limit));

        // Get the source flix for explanation generation
        Flix sourceFlix = null;
        if (includeExplanations) {
            sourceFlix = flixRepository.findById(flixId)
                    .map(flixMapper::daoToDto)
                    .orElse(null);
        }

        final Flix finalSourceFlix = sourceFlix;
        return relevancies.stream()
                .filter(f -> f.getSecond().getId() != flixId)
                .filter(r -> r.getScore() >= minScore)
                .map(relevancy -> {
                    Flix recommendedFlix = flixMapper.daoToDto(relevancy.getSecond());
                    if (includeExplanations && finalSourceFlix != null) {
                        var reasons = explanationService.explainRecommendation(
                                finalSourceFlix, recommendedFlix, relevancy.getScore());
                        return new RecommendationDto(recommendedFlix, relevancy.getScore(), reasons);
                    }
                    return new RecommendationDto(recommendedFlix, relevancy.getScore());
                })
                .toList();
    }
}
