package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixRepository;
import org.danuja25.cinesurfer.dataaccess.model.poster.PosterEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.FlixSearchParams;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Stream;

import static java.util.Objects.nonNull;
import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
public class FlixHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(FlixHandler.class);

    @Autowired
    private FlixRepository flixRepository;
    @Autowired
    private CastMemberRepository castMemberRepository;
    @Autowired
    private TagRepository tagRepository;
    private FlixMapper flixMapper;

    public FlixHandler(FlixRepository flixRepository) {
        this.flixRepository = flixRepository;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public Flix getFlix(String name) {
        return flixMapper.daoToDto(flixRepository.findByName(name));
    }

    public Optional<Flix> getFlix(long id) {
        return flixRepository.findDetailedById(id)
                .map(flixMapper::daoToDto);
    }

    @Deprecated
    public List<Flix> getAllFlixes() {
        LOGGER.warn("getAllFlixes() is deprecated. Use paginated version instead.");
        return getAllFlixes(PageRequest.of(0, 50)).getContent();
    }

    public Page<Flix> getAllFlixes(Pageable pageable) {
        return flixRepository.findAll(pageable).map(flixMapper::daoToDto);
    }

    public List<FlixEntity> getAllFlixEntities() {
        return flixRepository.findAll().stream().toList();
    }

    public List<Flix> getFlixesWithoutImdbid() {
        return flixRepository.findByImdbIdIsNull().stream().filter(Objects::nonNull).map(flixMapper::daoToDtoWithoutPosterAndCast).toList();
    }

    public List<Flix> getAllFlixesWithoutPosterAndCast() {
        return flixRepository.findAllWithoutPosterAndCast()
                .stream()
                .filter(Objects::nonNull)
                .map(flixMapper::daoToDtoWithoutPosterAndCast)
                .toList();
    }

    public Stream<Flix> streamAllFlixes() {
        return flixRepository.findAll().stream().map(flixMapper::daoToDto);
    }

    public List<Flix> getFlixes(FlixSearchParams params) {
        var page = Math.max(0, params.getPageNo() - 1);
        var paging = PageRequest.of(page, params.getPageSize(), getSortOrder(params));
        var idPage = flixRepository.pageIdsByName(params.getName(), paging);
        if (idPage.isEmpty()) return List.of();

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

    public Flix addFlix(Flix flix) {
        FlixEntity flixEntity = flixMapper.dtoToDao(flix);
        PosterEntity poster = flixEntity.getPoster();
        if (poster != null) {
            if (poster.getImage() != null && poster.getImage().length > 0) {
                poster.setFlix(flixEntity);
            } else {
                LOGGER.warn("Poster for {} not saved due to missing image data", flixEntity.getName());
                flixEntity.setPoster(null);
            }
        }
        FlixEntity saved = flixRepository.save(flixEntity);
        return flixMapper.daoToDto(saved);
    }

    public Optional<Flix> updateFlix(long id, Flix flix) {
        return flixRepository.findById(id).map(existing -> {
            FlixEntity updated = flixMapper.dtoToDao(flix);
            updated.setId(existing.getId());
            PosterEntity poster = updated.getPoster();
            if (poster != null) {
                if (poster.getImage() != null && poster.getImage().length > 0) {
                    poster.setFlix(updated);
                } else {
                    LOGGER.warn("Poster for {} not saved due to missing image data", updated.getName());
                    updated.setPoster(null);
                }
            }
            FlixEntity saved = flixRepository.save(updated);
            return flixMapper.daoToDto(saved);
        });
    }

    @Transactional
    public void saveAll(List<Flix> flixes) {
        if (flixes == null || flixes.isEmpty()) {
            LOGGER.debug("No flixes to save");
            return;
        }

        LOGGER.info("Saving {} flixes", flixes.size());
        int successCount = 0;
        int errorCount = 0;

        for (Flix flix : flixes) {
            try {
                saveSingleFlix(flix);
                successCount++;
            } catch (Exception e) {
                LOGGER.error("Failed to save flix '{}': {}", flix.getName(), e.getMessage());
                errorCount++;
            }
        }

        LOGGER.info("Batch save complete. Success: {}, Errors: {}", successCount, errorCount);
    }

    /**
     * Save a single flix with proper cast member duplicate handling
     */
    @Transactional
    protected void saveSingleFlix(Flix flix) {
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
            Set<CastMemberEntity> persistedCast = new HashSet<>();

            for (CastMember castMember : flix.getCast()) {
                try {
                    CastMemberEntity castEntity = getOrCreateCastMember(castMember);
                    if (castEntity != null) {
                        persistedCast.add(castEntity);
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to persist cast member '{}' for flix '{}': {}",
                            castMember.name(), flix.getName(), e.getMessage());
                }
            }

            flixEntity.setCast(persistedCast);
        }

        // Handle tags
        if (flix.getTags() != null && !flix.getTags().isEmpty()) {
            Set<Tag> persistedTags = new HashSet<>();
            for (Tag tag : flix.getTags()) {
                try {
                    Tag persistedTag = getOrCreateTag(tag);
                    if (persistedTag != null) {
                        persistedTags.add(persistedTag);
                    }
                } catch (Exception e) {
                    LOGGER.warn("Failed to persist tag '{}' for flix '{}': {}",
                            tag.getName(), flix.getName(), e.getMessage());
                }
            }
            flixEntity.setTags(persistedTags);
        }

        // Save flix (cascade will handle poster)
        flixRepository.save(flixEntity);
        LOGGER.debug("Saved flix '{}'", flix.getName());
    }

    /**
     * Get existing cast member or create new one with proper duplicate handling
     * This method is synchronized at the database level using findByImdbId
     */
    private CastMemberEntity getOrCreateCastMember(CastMember castMember) {
        if (castMember == null || isBlank(castMember.imdbId())) {
            LOGGER.warn("Skipping invalid cast member");
            return null;
        }

        CastMemberEntity castEntity = castMemberRepository.findByImdbId(castMember.imdbId());

        if (castEntity != null) {
            boolean needsUpdate = false;

            if (!castEntity.getName().equals(castMember.name())) {
                castEntity.setName(castMember.name());
                needsUpdate = true;
            }

            if (castMember.photo() != null && castMember.photo().image() != null) {
                if (castEntity.getPhoto() == null) {
                    CastPhotoEntity photoEntity = new CastPhotoEntity(
                            castMember.photo().image(),
                            castEntity
                    );
                    castEntity.setPhoto(photoEntity);
                    needsUpdate = true;
                }
            }

            if (needsUpdate) {
                try {
                    castEntity = castMemberRepository.save(castEntity);
                    LOGGER.debug("Updated cast member '{}'", castMember.name());
                } catch (Exception e) {
                    LOGGER.warn("Failed to update cast member '{}': {}",
                            castMember.name(), e.getMessage());
                }
            }
            return castEntity;
        }

        // Create new cast member
        try {
            castEntity = new CastMemberEntity(castMember.name(), castMember.imdbId());
            castEntity.setFavourite(castMember.favourite());

            if (castMember.photo() != null && castMember.photo().image() != null) {
                CastPhotoEntity photoEntity = new CastPhotoEntity(
                        castMember.photo().image(),
                        castEntity
                );
                castEntity.setPhoto(photoEntity);
            }

            castEntity = castMemberRepository.saveAndFlush(castEntity);
            LOGGER.debug("Created new cast member '{}' ({})",
                    castMember.name(), castMember.imdbId());
            return castEntity;
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            LOGGER.debug("Duplicate cast member detected, fetching existing: {}", castMember.imdbId());
            castEntity = castMemberRepository.findByImdbId(castMember.imdbId());
            if (castEntity == null) {
                LOGGER.error("Cast member '{}' vanished after duplicate detection", castMember.imdbId());
                return null;
            }
            return castEntity;
        }
    }

    /**
     * Get existing tag or create new one
     */
    private Tag getOrCreateTag(Tag tag) {
        if (tag == null || isBlank(tag.getName())) {
            return null;
        }

        Tag existing = tagRepository.findById(tag.getName()).orElse(null);

        if (existing != null) {
            return existing;
        }

        try {
            return tagRepository.saveAndFlush(tag);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            return tagRepository.findById(tag.getName()).orElse(null);
        }
    }

    private void updateFlixEntity(FlixEntity entity, Flix dto) {
        if (dto.getName() != null) entity.setName(dto.getName());
        if (dto.getYear() > 0) entity.setYear(dto.getYear());
        if (dto.getImdbId() != null) entity.setImdbId(dto.getImdbId());
        if (dto.getType() != null) entity.setType(dto.getType());
        if (dto.getSize() != null) entity.setSize(dto.getSize());
        entity.setDeleted(dto.isDeleted());
    }

    public void updateImdbId(long flixId, String imdbId) {
        flixRepository.findById(flixId).ifPresent(flix -> {
            flix.setImdbId(imdbId);
            flixRepository.save(flix);
        });
    }

//    public Page<EmployeeProjectView> findEmployeeProjectsExampleMatcher(EmployeeRequestDTO employeeRequestDTO)
//    {
//        /* Build Search object */
//        EmployeeProjectView employeeProjectView=new EmployeeProjectView();
//        employeeProjectView.setEmployeeId(employeeRequestDTO.getEmployeeId());
//        employeeProjectView.setLastName(employeeRequestDTO.getFilterText());
//        employeeProjectView.setFirstName(employeeRequestDTO.getFilterText());
//        try
//        {
//            employeeProjectView.setProjectId(Long.valueOf(employeeRequestDTO.getFilterText()));
//            employeeProjectView.setProjectBudget(Double.valueOf(employeeRequestDTO.getFilterText()));
//        }
//        catch (Exception e)
//        {
//            log.debug("Supplied filter text is not a Number");
//        }
//        employeeProjectView.setProjectName(employeeRequestDTO.getFilterText());
//        employeeProjectView.setProjectLocation(employeeRequestDTO.getFilterText());
//
//        /* Build Example and ExampleMatcher object */
//        ExampleMatcher customExampleMatcher = ExampleMatcher.matchingAny()
//                                                            .withMatcher("firstName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("lastName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectId", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectName", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectLocation", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase())
//                                                            .withMatcher("projectBudget", ExampleMatcher.GenericPropertyMatchers.contains().ignoreCase());
//
//        Example<EmployeeProjectView> employeeExample= Example.of(employeeProjectView, customExampleMatcher);
//
//        /* Get employees based on search criteria*/
//        return employeeProjectViewRepository.findAll(employeeExample, PageRequest.of(employeeRequestDTO.getCurrentPageNumber(),
//                employeeRequestDTO.getPageSize(), Sort.by(employeeRequestDTO.getSortColumnName()).descending()));
//    }

    private static Sort getSortOrder(FlixSearchParams params) {
        if (params.getSortBy().isBlank()) {
            return Sort.by("name")
                    .ascending();
        } else if (params.getSortOrder().equalsIgnoreCase("asc")) {
            return Sort.by(params.getSortBy())
                    .ascending();
        } else if (params.getSortOrder().equalsIgnoreCase("desc")) {
            return Sort.by(params.getSortBy())
                    .descending();
        }
        return Sort.by(params.getSortBy())
                .ascending();
    }
}
