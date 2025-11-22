package org.danuja25.cinesurfer.handler;

import org.danuja25.cinesurfer.dataaccess.model.tag.Tag;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.mapper.FlixMapper;
import org.mapstruct.factory.Mappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static org.apache.commons.lang3.StringUtils.isBlank;

@Service
public class TagHandler {
    @Autowired
    private TagRepository tagRepository;
    private FlixMapper flixMapper;

    public TagHandler(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
        this.flixMapper = Mappers.getMapper(FlixMapper.class);
    }

    public List<Tag> searchTags(String name) {
        if (name == null || name.isBlank()) {
            return tagRepository.findAll();
        }
        return tagRepository.findByNameContainingIgnoreCase(name);
    }

    public List<Flix> getFlixesForTag(String tagName) {
        Tag tag = tagRepository.findDetailedByName(tagName);
        if (tag == null || tag.getFlixSet() == null) {
            return List.of();
        }
        return tag.getFlixSet().stream()
                .map(flixMapper::daoToDtoWithPosterOnly)
                .collect(Collectors.toList());
    }

    public List<Tag> getFavouriteTags() {
        return tagRepository.findByFavouriteTrue();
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
    Tag getOrCreateTag(Tag tag) {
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
}
