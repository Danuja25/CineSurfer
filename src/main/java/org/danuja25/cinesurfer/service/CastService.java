package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.mapper.CastMapper;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
public class CastService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CastService.class);

    @Autowired
    private CastMemberRepository castMemberRepository;
    private final CastMapper castMapper;
    private final FlixMapper flixMapper;

    public CastService(CastMemberRepository castMemberRepository) {
        this.castMemberRepository = castMemberRepository;
        this.castMapper = Mappers.getMapper(CastMapper.class);
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public CastMember getCastMember(String imdbId) {
        return getCastMemberDetails(imdbId);
    }

    public List<CastMember> search(String name, int page, int size, String sortBy, String direction) {
        return searchCastMembers(name, page, size, sortBy, direction);
    }

    public List<CastMemberEntity> getAllCastMemberEntities() {
        return castMemberRepository.findAll().stream().toList();
    }

    public List<CastMember> getFavouriteCastMembers() {
        return castMemberRepository.findByFavouriteTrue()
                .stream()
                .map(castMapper::daoToDto)
                .collect(Collectors.toList());
    }

    public void markFavourite(String imdbId) {
        updateFavourite(imdbId, true);
    }

    public void unmarkFavourite(String imdbId) {
        updateFavourite(imdbId, false);
    }

    public List<CastMember> searchCastMembers(String name, int page, int size, String sortBy, String direction) {
        Sort sort = Sort.by(Sort.Direction.fromString(direction), sortBy);
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<CastMemberEntity> entities;
        if (name == null || name.isBlank()) {
            entities = castMemberRepository.findAll(pageable);
        } else {
            entities = castMemberRepository.findByNameContainingIgnoreCase(name, pageable);
        }
        return entities.stream()
                .map(castMapper::daoToDtoWithoutFlixes)
                .collect(Collectors.toList());
    }

    public CastMember getCastMemberDetails(String imdbId) {
        if (isBlank(imdbId)) {
            LOGGER.warn("Cannot get cast member details with blank IMDb ID");
            return null;
        }

        CastMemberEntity entity = castMemberRepository.findDetailedByImdbId(imdbId);
        if (entity == null) {
            return null;
        }
        CastPhoto photo = null;
        if (entity.getPhoto() != null) {
            photo = new CastPhoto(entity.getPhoto().getId(), entity.getPhoto().getImage(), null);
        }
        Set<Flix> flixSet = entity.getFlixSet().stream()
                .map(flixMapper::daoToDtoWithPosterOnly)
                .collect(Collectors.toSet());
        return new CastMember(entity.getName(), entity.getImdbId(), photo, flixSet, entity.isFavourite());
    }

    public void updateFavourite(String imdbId, boolean favourite) {
        if (isBlank(imdbId)) {
            LOGGER.warn("Cannot update favourite status with blank IMDb ID");
            return;
        }

        CastMemberEntity entity = castMemberRepository.findByImdbId(imdbId);
        if (entity != null) {
            entity.setFavourite(favourite);
            castMemberRepository.save(entity);
        }
    }

    /**
     * Get existing cast member or create new one with proper duplicate handling
     * This method is synchronized at the database level using findByImdbId
     */
    @Transactional
    public CastMemberEntity getOrCreateCastMember(CastMember castMember) {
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
                            castEntity);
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
                        castEntity);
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
     * Save a cast member DTO, properly handling photo persistence
     */
    @Transactional
    public void save(CastMember dto) {
        if (dto == null) {
            LOGGER.warn("Cannot save null cast member");
            return;
        }

        if (isBlank(dto.imdbId())) {
            LOGGER.error("Cannot save cast member '{}' - no IMDb ID", dto.name());
            return;
        }

        try {
            // Find or create entity
            CastMemberEntity entity = castMemberRepository.findByImdbId(dto.imdbId());
            if (entity == null) {
                entity = new CastMemberEntity(dto.name(), dto.imdbId());
            } else {
                entity.setName(dto.name());
            }

            entity.setFavourite(dto.favourite());

            // Handle photo with proper bidirectional relationship
            if (dto.photo() != null && dto.photo().image() != null) {
                CastPhotoEntity photoEntity;

                if (entity.getPhoto() != null) {
                    // Update existing photo
                    photoEntity = entity.getPhoto();
                    photoEntity.setImage(dto.photo().image());
                } else {
                    // Create new photo
                    photoEntity = new CastPhotoEntity(dto.photo().image(), entity);
                    entity.setPhoto(photoEntity);
                }
            }

            castMemberRepository.save(entity);

            LOGGER.debug("Saved cast member '{}' ({})", dto.name(), dto.imdbId());

        } catch (Exception e) {
            LOGGER.error("Failed to save cast member '{}' ({})", dto.name(), dto.imdbId(), e);
            throw e;
        }
    }
}
