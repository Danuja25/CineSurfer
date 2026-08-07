package org.danuja25.cinesurfer.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.KafkaConfig;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixCastEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.outbox.OutboxEvent;
import org.danuja25.cinesurfer.dataaccess.model.outbox.OutboxRepository;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixDto;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.datatransfer.FlixType;
import org.danuja25.cinesurfer.datatransfer.Tag;
import org.danuja25.cinesurfer.event.FlixEvent;
import org.danuja25.cinesurfer.event.FlixEvent.EventType;
import org.danuja25.cinesurfer.exception.CineSurferExceptions.ProcessingException;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.danuja25.cinesurfer.util.FileNameParser;
import org.mapstruct.factory.Mappers;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static java.util.Objects.isNull;
import static java.util.Objects.nonNull;

@Slf4j
@Service
public class FlixService {

    private final FlixRepository flixRepository;
    private final CastService castService;
    private final TagService tagService;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transactionTemplate;
    private final FlixMapper flixMapper;

    public FlixService(final FlixRepository flixRepository,
            CastService castService, TagService tagService, OutboxRepository outboxRepository,
            ObjectMapper objectMapper, TransactionTemplate requiresNewTransactionTemplate) {
        this.flixRepository = flixRepository;
        this.castService = castService;
        this.tagService = tagService;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
        this.transactionTemplate = requiresNewTransactionTemplate;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public List<Flix> search(final FlixSearchParams params) {
        var page = Math.max(0, params.getPageNo() - 1);
        var paging = PageRequest.of(page, params.getPageSize(), getSortOrder(params));
        var idPage = flixRepository.pageIdsByName(params.getName(), paging);
        if (idPage.isEmpty())
            return List.of();

        if (nonNull(params.getName()) && !params.getName().isBlank()) {
            return flixRepository
                    .findByIdIn(idPage.getContent())
                    .stream()
                    .filter(Objects::nonNull)
                    .map(flixMapper::daoToDto)
                    .toList();
        }
        return flixRepository
                .findAllWithPaging(paging)
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDto)
                .toList();
    }

    @Cacheable(value = "flix-by-id", key = "#id", unless = "#result == null || !#result.isPresent()")
    public Optional<Flix> getFlix(long id) {
        return flixRepository.findDetailedById(id)
                .map(flixMapper::daoToDto);
    }

    public Page<Flix> getAllFlixes(Pageable pageable) {
        return flixRepository.findAll(pageable).map(flixMapper::daoToDto);
    }

    @Cacheable(value = "recent-flixes", key = "#n")
    public List<Flix> getRecentFlixes(int n) {
        PageRequest pageRequest = PageRequest.of(0, n, Sort.by(Sort.Direction.DESC, "modifiedDate"));
        return flixRepository.findAllWithPaging(pageRequest).stream()
                .map(flixMapper::daoToDto)
                .toList();
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixRepository.findAll();
    }

    public Stream<Flix> streamAllFlixes() {
        return flixRepository.findAll().stream().map(flixMapper::daoToDto);
    }

    @Transactional(readOnly = true)
    public List<Flix> getAllFlixesWithoutPosterAndCast() {
        try (Stream<FlixEntity> stream = flixRepository.findAllWithoutPosterAndCast().stream()) {
            return stream
                    .filter(Objects::nonNull)
                    .map(flixMapper::daoToDtoWithoutPosterAndCast)
                    .toList();
        }
    }

    public List<Flix> getFlixesWithoutImdbid() {
        return flixRepository.findByImdbIdIsNull().stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();
    }

    /**
     * Find all flixes featuring a given cast member.
     * Delegates to {@link CastService} which holds the authoritative cast → flix relationship.
     */
    public List<Flix> getFlixesForCast(final String castImdbId) {
        CastMember castMember = castService.getCastMember(castImdbId);
        if (castMember == null || castMember.flixSet() == null) {
            return List.of();
        }
        return castMember.flixSet();
    }

    public void assignImdbId(long flixId, String imdbId) {
        updateImdbId(flixId, imdbId);
        // Publish event
        flixRepository.findById(flixId).ifPresent(entity -> {
            FlixEvent event = FlixEvent.builder()
                    .flixId(entity.getId())
                    .name(entity.getName())
                    .year(entity.getYear())
                    .imdbId(imdbId)
                    .eventType(EventType.IMDB_ID_ASSIGNED)
                    .build();
            saveOutboxEvent(event, KafkaConfig.TOPIC_FLIX_UPDATED);
        });
    }

    public Flix createFlix(FlixDto flixDto) {
        Flix flix = mapDtoToFlix(flixDto);
        Flix created = addFlix(flix);

        // Publish event
        FlixEvent event = FlixEvent.builder()
                .flixId(created.getId())
                .name(created.getName())
                .year(created.getYear())
                .eventType(EventType.CREATED)
                .build();
        saveOutboxEvent(event, KafkaConfig.TOPIC_FLIX_CREATED);

        return created;
    }

    public Flix updateFlix(long id, FlixDto flixDto) {
        Flix flix = mapDtoToFlix(flixDto);
        Flix updated = updateFlixInternal(id, flix)
                .orElseThrow(() -> new ProcessingException("Flix not found", null));

        // Publish event
        FlixEvent event = FlixEvent.builder()
                .flixId(updated.getId())
                .name(updated.getName())
                .year(updated.getYear())
                .imdbId(updated.getImdbId())
                .eventType(EventType.UPDATED)
                .build();
        saveOutboxEvent(event, KafkaConfig.TOPIC_FLIX_UPDATED);

        return updated;
    }

    public Flix updateName(long id, String name) {
        Flix flix = getFlix(id)
                .orElseThrow(() -> new ProcessingException("Flix not found", null));
        flix.setName(name);
        Flix updated = updateFlixInternal(id, flix)
                .orElseThrow(() -> new ProcessingException("Flix not found", null));

        // Publish event
        FlixEvent event = FlixEvent.builder()
                .flixId(updated.getId())
                .name(updated.getName())
                .year(updated.getYear())
                .imdbId(updated.getImdbId())
                .eventType(EventType.UPDATED)
                .build();
        saveOutboxEvent(event, KafkaConfig.TOPIC_FLIX_UPDATED);

        return updated;
    }

    public void getSeries(List<Flix> movies) {
        movies.stream()
                .filter(item -> isNull(item.getImdbId()) && !(item.getName().contains("YTS")))
                .forEach(item -> {
                    // Use FileNameParser for robust path-based parsing
                    FileNameParser.ParseResult result = FileNameParser.parseFromPath(item.getPath());

                    if (result.hasTitle()) {
                        item.setName(result.title());
                    }
                    if (result.hasYear()) {
                        item.setYear(result.year());
                    }
                    if (result.type() != null) {
                        item.setType(result.type());
                    }
                });
    }

    @Caching(evict = {
        @CacheEvict(value = "flix-by-id", allEntries = true),
        @CacheEvict(value = "recent-flixes", allEntries = true)
    })
    public Flix addFlix(Flix flix) {
        FlixEntity flixEntity = flixMapper.dtoToDao(flix);
        PosterEntity poster = flixEntity.getPoster();
        if (poster != null) {
            if (poster.getImage() != null && poster.getImage().length > 0) {
                poster.setFlix(flixEntity);
            } else {
                log.warn("Poster for {} not saved due to missing image data", flixEntity.getName());
                flixEntity.setPoster(null);
            }
        }
        FlixEntity saved = flixRepository.save(flixEntity);
        return flixMapper.daoToDto(saved);
    }

    @Caching(evict = {
        @CacheEvict(value = "flix-by-id", key = "#id"),
        @CacheEvict(value = "recent-flixes", allEntries = true)
    })
    public Optional<Flix> updateFlixInternal(long id, Flix flix) {
        return flixRepository.findById(id).map(existing -> {
            updateFlixEntity(existing, flix);
            FlixEntity saved = flixRepository.save(existing);
            return flixMapper.daoToDto(saved);
        });
    }

    /**
     * Saves a list of flixes, each in its own transaction.
     */
    public void saveAll(List<Flix> flixes) {
        if (flixes == null || flixes.isEmpty()) {
            log.debug("No flixes to save");
            return;
        }

        log.info("Saving {} flixes", flixes.size());
        int successCount = 0;
        int errorCount = 0;

        for (Flix flix : flixes) {
            try {
                transactionTemplate.executeWithoutResult(status -> saveSingleFlix(flix));
                successCount++;
            } catch (Exception e) {
                log.error("Failed to save flix '{}': {}", flix.getName(), e.getMessage());
                errorCount++;
            }
        }

        log.info("Batch save complete. Success: {}, Errors: {}", successCount, errorCount);
    }

    /**
     * Saves a single enriched flix in its own transaction.
     */
    @Caching(evict = {
        @CacheEvict(value = "flix-by-id", allEntries = true),
        @CacheEvict(value = "recent-flixes", allEntries = true)
    })
    public void saveEnrichedFlix(Flix flix) {
        transactionTemplate.executeWithoutResult(status -> saveSingleFlix(flix));
    }

    /**
     * Saves a single flix entity with its cast and tags.
     */
    private void saveSingleFlix(Flix flix) {
        FlixEntity flixEntity;

        // Find existing or create new flix entity
        if (flix.getId() > 0) {
            flixEntity = flixRepository.findById(flix.getId()).orElse(null);
            if (flixEntity != null) {
                updateFlixEntity(flixEntity, flix);
            } else {
                flixEntity = flixMapper.dtoToDao(flix);
            }
        } else {
            flixEntity = flixMapper.dtoToDao(flix);
        }

        // Handle cast members with duplicate protection
        if (flix.getCast() != null && !flix.getCast().isEmpty()) {
            List<FlixCastEntity> persistedCast = new ArrayList<>();
            
            int order = 0;
            for (CastMember castMember : flix.getCast()) {
                try {
                    CastMemberEntity castEntity = castService.getOrCreateCastMember(castMember);
                    if (castEntity != null) {
                        FlixCastEntity fce = new FlixCastEntity();
                        fce.setCastMember(castEntity);
                        fce.setFlix(flixEntity);
                        fce.setCastOrder(castMember.order() != null ? castMember.order() : order++);
                        persistedCast.add(fce);
                    }
                } catch (Exception e) {
                    log.warn("Failed to persist cast member '{}' for flix '{}': {}",
                            castMember.name(), flix.getName(), e.getMessage());
                    throw e;
                }
            }

            if (flixEntity.getCastMappings() == null) {
                flixEntity.setCastMappings(persistedCast);
            } else {
                flixEntity.getCastMappings().clear();
                flixEntity.getCastMappings().addAll(persistedCast);
            }
        }

        // Handle tags
        if (flix.getTags() != null && !flix.getTags().isEmpty()) {
            Set<TagEntity> persistedTags = new HashSet<>();
            for (Tag tag : flix.getTags()) {
                try {
                    TagEntity persistedTag = tagService.getOrCreateTag(tag);
                    if (persistedTag != null) {
                        persistedTags.add(persistedTag);
                    }
                } catch (Exception e) {
                    log.warn("Failed to persist tag '{}' for flix '{}': {}",
                            tag.name(), flix.getName(), e.getMessage());
                    throw e;
                }
            }
            
            if (flixEntity.getTags() == null) {
                flixEntity.setTags(persistedTags);
            } else {
                flixEntity.getTags().clear();
                flixEntity.getTags().addAll(persistedTags);
            }
        }

        // Save flix (cascade will handle poster)
        if (flixEntity.getPoster() != null) {
            flixEntity.getPoster().setFlix(flixEntity);
        }
        flixRepository.save(flixEntity);
        log.debug("Saved flix '{}'", flix.getName());
    }

    private void updateFlixEntity(FlixEntity entity, Flix dto) {
        if (dto.getName() != null)
            entity.setName(dto.getName());
        if (dto.getYear() > 0)
            entity.setYear(dto.getYear());
        if (dto.getImdbId() != null)
            entity.setImdbId(dto.getImdbId());
        if (dto.getType() != null)
            entity.setType(dto.getType());
        if (dto.getSize() != null)
            entity.setSize(dto.getSize());
        entity.setDeleted(dto.isDeleted());
        if (dto.getPoster() != null && dto.getPoster().image() != null && dto.getPoster().image().length > 0) {
            PosterEntity poster = entity.getPoster();
            if (poster == null) {
                poster = new PosterEntity();
                entity.setPoster(poster);
            }
            poster.setImage(dto.getPoster().image());
            poster.setFlix(entity);
        } else if (dto.getPoster() == null) {
            entity.setPoster(null);
        }
    }

    public void updateImdbId(long flixId, String imdbId) {
        flixRepository.findById(flixId).ifPresent(flix -> {
            flix.setImdbId(imdbId);
            flixRepository.save(flix);
        });
    }

    private static Sort getSortOrder(FlixSearchParams params) {
        if (params.getSortBy() == null || params.getSortBy().isBlank()) {
            return Sort.by("name").ascending();
        } else if (params.getSortOrder().equalsIgnoreCase("asc")) {
            return Sort.by(params.getSortBy()).ascending();
        } else if (params.getSortOrder().equalsIgnoreCase("desc")) {
            return Sort.by(params.getSortBy()).descending();
        }
        return Sort.by(params.getSortBy()).ascending();
    }

    private void saveOutboxEvent(FlixEvent event, String topic) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxEvent outboxEvent = OutboxEvent.builder()
                    .aggregateType("FLIX")
                    .aggregateId(String.valueOf(event.getFlixId()))
                    .eventType(topic)
                    .payload(payload)
                    .createdAt(java.time.LocalDateTime.now())
                    .build();
            outboxRepository.save(outboxEvent);
        } catch (Exception e) {
            log.error("Failed to save outbox event: {}", event, e);
            throw new ProcessingException("Failed to save outbox event", e);
        }
    }

    private Flix mapDtoToFlix(FlixDto dto) {
        Flix flix = new Flix();
        flix.setName(dto.getName());
        if (dto.getYear() != null) {
            flix.setYear(dto.getYear());
        }
        if (dto.getType() != null) {
            flix.setType(FlixType.valueOf(dto.getType()));
        }
        if (dto.getSizeInGB() != null) {
            flix.setSize(dto.getSizeInGB());
        }
        return flix;
    }
}
