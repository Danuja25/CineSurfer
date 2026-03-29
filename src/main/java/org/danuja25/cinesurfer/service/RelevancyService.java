package org.danuja25.cinesurfer.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.Timer.Sample;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.RecommendationDto;
import org.danuja25.cinesurfer.datatransfer.Relevancy;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.danuja25.cinesurfer.mapper.RelevancyMapper;
import org.danuja25.cinesurfer.relevancy.MovieRelevancyService;
import org.mapstruct.factory.Mappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class RelevancyService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RelevancyService.class);

    private final RelevancyRepository relevancyRepository;
    private final FlixRepository flixRepository;
    private final MovieRelevancyService relevancyService;
    private final RelevancyPersistenceService persistenceService;
    private final RecommendationExplanationService explanationService;
    private final FlixMapper flixMapper;
    private final RelevancyMapper relevancyMapper;
    private final MeterRegistry meterRegistry;
    private final Counter relevancyBatchCounter;
    private final Counter relevancyEntityCounter;
    private final Timer relevancyBatchTimer;
    private final AtomicReference<List<Flix>> comparisonCache = new AtomicReference<>();

    public RelevancyService(RelevancyRepository relevancyRepository,
            FlixRepository flixRepository,
            MovieRelevancyService relevancyService,
            RelevancyPersistenceService persistenceService,
            RecommendationExplanationService explanationService,
            MeterRegistry meterRegistry) {
        this.relevancyRepository = relevancyRepository;
        this.flixRepository = flixRepository;
        this.relevancyService = relevancyService;
        this.persistenceService = persistenceService;
        this.explanationService = explanationService;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
        this.relevancyMapper = Mappers.getMapper(RelevancyMapper.class);
        this.meterRegistry = meterRegistry;
        this.relevancyBatchCounter = meterRegistry.counter("cinesurfer_relevancy_batches_total");
        this.relevancyEntityCounter = meterRegistry.counter("cinesurfer_relevancies_processed_total");
        this.relevancyBatchTimer = meterRegistry.timer("cinesurfer_relevancy_batch_duration");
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
                                Optional<RelevancyEntity> relevancy = existingScores.stream()
                                        .filter(r -> r.getSecond().getId() == f.getId()).findFirst();
                                if (relevancy.isPresent()) {
                                    var newScore = relevancyService.calculateEqualityWithExistingScore(flix, f,
                                            relevancy.get().getScore());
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

    @Transactional(propagation = Propagation.NEVER)
    public void calculateRelevancies() {
        int batchSize = 100;
        int processed = 0;
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        Page<FlixEntity> flixPage;
        do {
            Pageable pageable = PageRequest.of(processed / Math.max(batchSize, 1), batchSize);
            flixPage = flixRepository.findAllWithoutPosterAndCast(pageable);
            List<Flix> currentBatch = flixPage.getContent().stream()
                    .filter(Objects::nonNull)
                    .map(flixMapper::daoToDtoWithoutPosterAndCast)
                    .toList();
            if (!currentBatch.isEmpty()) {
                futures.add(processBatch(currentBatch));
                processed += currentBatch.size();
            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        } while (flixPage.hasNext());
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private List<Flix> getAllFlixesForComparison() {
        List<Flix> cached = comparisonCache.get();
        if (cached != null) {
            return cached;
        }
        synchronized (comparisonCache) {
            List<Flix> current = comparisonCache.get();
            if (current == null) {
                current = flixRepository.findAllWithoutPosterAndCast().stream()
                        .filter(Objects::nonNull)
                        .map(flixMapper::daoToDtoWithoutPosterAndCast)
                        .toList();
                comparisonCache.set(Collections.unmodifiableList(current));
            }
            return comparisonCache.get();
        }
    }

    @Async
    public CompletableFuture<Void> processBatch(List<Flix> batch) {
        Sample sample = Timer.start(meterRegistry);
        List<RelevancyEntity> relevancies = new ArrayList<>();
        List<Flix> comparisons = getAllFlixesForComparison();
        for (Flix flix : batch) {
            for (Flix comparison : comparisons) {
                if (!Objects.equals(flix.getId(), comparison.getId())) {
                    double score = relevancyService.calculateRelevancySymmetric(flix, comparison);
                    relevancies.add(createRelevancyEntity(flix, comparison, score));
                }
            }
        }
        if (!relevancies.isEmpty()) {
            persistenceService.saveBatch(relevancies);
        }
        relevancyBatchCounter.increment();
        if (!relevancies.isEmpty()) {
            relevancyEntityCounter.increment(relevancies.size());
        }
        sample.stop(relevancyBatchTimer);
        return CompletableFuture.completedFuture(null);
    }

    private RelevancyEntity createRelevancyEntity(Flix flix, Flix comparison, double score) {
        return relevancyMapper.dtoToDao(new Relevancy(null, flix, comparison, score));
    }
}
