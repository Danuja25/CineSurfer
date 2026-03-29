package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.tag.TagEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Tag;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.danuja25.cinesurfer.mapper.TagMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
public class TagService {
    @Autowired
    private TagRepository tagRepository;
    private FlixMapper flixMapper;
    private TagMapper tagMapper;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
        this.tagMapper = Mappers.getMapper(TagMapper.class);
    }

    public List<Tag> search(String name) {
        List<TagEntity> tagEntitis;
        if (name == null || name.isBlank()) {
            tagEntitis = tagRepository.findAll();
        } else {
            tagEntitis = tagRepository.findByNameContainingIgnoreCase(name);
        }
        return tagEntitis.stream()
                .map(tagMapper::daoToDto)
                .collect(Collectors.toList());
    }

    public List<Flix> getFlixesForTag(String tagName) {
        var tag = tagRepository.findDetailedByName(tagName);
        if (tag == null || tag.getFlixSet() == null) {
            return List.of();
        }
        return tag.getFlixSet().stream()
                .map(flixMapper::daoToDtoWithPosterOnly)
                .collect(Collectors.toList());
    }

    public List<Tag> getFavouriteTags() {
        var tagEntitis = tagRepository.findByFavouriteTrue();
        return tagEntitis.stream()
                .map(tagMapper::daoToDto)
                .collect(Collectors.toList());
    }

    public void markFavourite(String tagName) {
        updateFavourite(tagName, true);
    }

    public void unmarkFavourite(String tagName) {
        updateFavourite(tagName, false);
    }

    public void updateFavourite(String tagName, boolean favourite) {
        tagRepository.findById(tagName).ifPresent(tag -> {
            tag.setFavourite(favourite);
            tagRepository.save(tag);
        });
    }

    /**
     * Get existing tag or create new one
     */
    public TagEntity getOrCreateTag(Tag tag) {
        if (tag == null || isBlank(tag.name())) {
            return null;
        }
        TagEntity existing = tagRepository.findDetailedByName(tag.name());
        if (existing != null) {
            return existing;
        }

        TagEntity tagEntity = tagMapper.dtoToDao(tag);
        try {
            return tagRepository.saveAndFlush(tagEntity);
        } catch (org.springframework.dao.DataIntegrityViolationException e) {
            return tagRepository.findDetailedByName(tag.name());
        }
    }
}
