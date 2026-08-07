package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.tag.TagEntity;
import org.danuja25.cinesurfer.dataaccess.model.tag.TagRepository;
import org.danuja25.cinesurfer.dataaccess.model.flix.FlixEntity;
import org.danuja25.cinesurfer.datatransfer.Flix;
import org.danuja25.cinesurfer.datatransfer.Tag;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class TagServiceTest {

    @Mock
    private TagRepository tagRepository;

    @InjectMocks
    private TagService tagService;

    private TagEntity tagEntity;
    private Tag tagDto;

    @BeforeEach
    void setUp() {
        tagEntity = new TagEntity();
        tagEntity.setName("action");
        tagEntity.setFavourite(false);

        tagDto = new Tag("action", null, false);
    }

    @Test
    void search_ReturnsAllTags_ForBlankName() {
        when(tagRepository.findAll()).thenReturn(List.of(tagEntity));
        List<Tag> results = tagService.search("");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).isEqualTo("action");
    }

    @Test
    void search_ReturnsTagsByName() {
        when(tagRepository.findByNameContainingIgnoreCase("act")).thenReturn(List.of(tagEntity));
        List<Tag> results = tagService.search("act");
        assertThat(results).hasSize(1);
        assertThat(results.get(0).name()).isEqualTo("action");
    }

    @Test
    void getFlixesForTag_ReturnsFlixes() {
        FlixEntity flix = new FlixEntity();
        flix.setId(10L);
        flix.setName("Die Hard");
        tagEntity.setFlixSet(Set.of(flix));
        when(tagRepository.findDetailedByName("action")).thenReturn(tagEntity);

        List<Flix> results = tagService.getFlixesForTag("action");

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getId()).isEqualTo(10L);
    }

    @Test
    void getFlixesForTag_ReturnsEmptyIfTagNotFound() {
        when(tagRepository.findDetailedByName("action")).thenReturn(null);
        List<Flix> results = tagService.getFlixesForTag("action");
        assertThat(results).isEmpty();
    }

    @Test
    void getFavouriteTags_ReturnsTags() {
        tagEntity.setFavourite(true);
        when(tagRepository.findByFavouriteTrue()).thenReturn(List.of(tagEntity));
        List<Tag> results = tagService.getFavouriteTags();
        assertThat(results).hasSize(1);
        assertThat(results.get(0).favourite()).isTrue();
    }

    @Test
    void markFavourite_UpdatesStatus() {
        when(tagRepository.findById("action")).thenReturn(Optional.of(tagEntity));
        tagService.markFavourite("action");
        assertThat(tagEntity.isFavourite()).isTrue();
        verify(tagRepository).save(tagEntity);
    }

    @Test
    void unmarkFavourite_UpdatesStatus() {
        tagEntity.setFavourite(true);
        when(tagRepository.findById("action")).thenReturn(Optional.of(tagEntity));
        tagService.unmarkFavourite("action");
        assertThat(tagEntity.isFavourite()).isFalse();
        verify(tagRepository).save(tagEntity);
    }

    @Test
    void updateFavourite_DoesNothingIfNotFound() {
        when(tagRepository.findById("action")).thenReturn(Optional.empty());
        tagService.updateFavourite("action", true);
        verify(tagRepository, never()).save(any());
    }

    @Test
    void getOrCreateTag_CreatesNew() {
        when(tagRepository.findDetailedByName("action")).thenReturn(null);
        when(tagRepository.saveAndFlush(any(TagEntity.class))).thenReturn(tagEntity);

        TagEntity result = tagService.getOrCreateTag(tagDto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("action");
        verify(tagRepository).saveAndFlush(any(TagEntity.class));
    }

    @Test
    void getOrCreateTag_ReturnsExisting() {
        when(tagRepository.findDetailedByName("action")).thenReturn(tagEntity);
        TagEntity result = tagService.getOrCreateTag(tagDto);
        assertThat(result).isSameAs(tagEntity);
        verify(tagRepository, never()).saveAndFlush(any());
    }

    @Test
    void getOrCreateTag_ReturnsNullForBlankName() {
        TagEntity result = tagService.getOrCreateTag(new Tag("", null, false));
        assertThat(result).isNull();
    }

    @Test
    void getOrCreateTag_HandlesDataIntegrityViolation() {
        when(tagRepository.findDetailedByName("action"))
                .thenReturn(null)
                .thenReturn(tagEntity);
        when(tagRepository.saveAndFlush(any(TagEntity.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        TagEntity result = tagService.getOrCreateTag(tagDto);

        assertThat(result).isSameAs(tagEntity);
    }
}
