package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Relevancy;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.danuja25.cinesurfer.mapper.RelevancyMapper;
import org.danuja25.cinesurfer.relevancy.MovieRelevancyService;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class RelevancyHandler {

    @Autowired
    private RelevancyRepository relevancyRepository;

    @Autowired
    private FlixRepository flixRepository;
    private FlixMapper flixMapper;

    @Autowired
    private MovieRelevancyService relevancyService;
    private RelevancyMapper relevancyMapper;

    public RelevancyHandler() {
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
        this.relevancyMapper = Mappers.getMapper(RelevancyMapper.class);
    }

    public List<RecommendationDto> getRelevantFlixes(long flixId, int limit, double minScore) {
        var relevancies = relevancyRepository.findByFirst_IdOrderByScoreDesc(flixId, Limit.of(limit));

        return relevancies.stream()
                .filter(f -> f.getSecond().getId() != flixId)
                .filter(r -> r.getScore() >= minScore)
                .map(relevancy -> new RecommendationDto(flixMapper.daoToDto(relevancy.getSecond()), relevancy.getScore()))
                .toList();
    }

    public void calculateEqualitiesWithExistingRelevancies() {
        var firstEntities = flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();
        var secondEntities = flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();

        firstEntities
                .forEach(flix -> {
                    System.out.printf("Calculating relevancy scores for %s%n", flix.getName());
                    var existingScores = relevancyRepository.findByFirst_IdOrderByScoreDesc(flix.getId(), null);
                    secondEntities
                            .forEach(f -> {
                                Optional<RelevancyEntity> relevancy = existingScores.stream().filter(r -> r.getSecond().getId() == f.getId()).findFirst();
                                if(relevancy.isPresent()) {
                                    var newScore = relevancyService.calculateEqualityWithExistingScore(flix, f, relevancy.get().getScore());
                                    relevancy.get().setScore(newScore);
                                }
                            });
                    relevancyRepository.saveAll(existingScores);
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                });
    }

    public void calculateRelevancies() {
        var firstEntities = flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();
        var secondEntities = flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();

        firstEntities
                .forEach(flix -> {
                    System.out.printf("Calculating relevancy scores for %s%n", flix.getName());
                    var flixRelevancies = secondEntities.stream()
                            .map(f -> {
                                var score = relevancyService.calculateRelevancySymmetric(flix, f);
                                return new Relevancy(null, flix, f, score);
                            })
                            .map(relevancyMapper::dtoToDao)
                            .toList();
                    relevancyRepository.saveAll(flixRelevancies);
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                    }
                });
    }

    public record RecommendationDto(Flix flix, double score) {
    }

}
