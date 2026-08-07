package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberEntity;
import org.danuja25.cinesurfer.dataaccess.model.castMember.CastMemberRepository;
import org.danuja25.cinesurfer.dataaccess.model.castPhoto.CastPhotoEntity;
import org.danuja25.cinesurfer.datatransfer.CastMember;
import org.danuja25.cinesurfer.datatransfer.CastPhoto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CastServiceTest {

    @Mock
    private CastMemberRepository castMemberRepository;

    @Mock
    private BlobStorageService blobStorageService;

    @InjectMocks
    private CastService castService;

    private CastMemberEntity entity;
    private CastMember dto;

    @BeforeEach
    void setUp() {
        org.springframework.test.util.ReflectionTestUtils.setField(castService, "blobStorageService", blobStorageService);
        entity = new CastMemberEntity("Tom Hanks", "nm0000158");
        entity.setFavourite(false);
        entity.setFlixSet(Collections.emptySet());

        dto = new CastMember("Tom Hanks", "nm0000158", null, Collections.emptyList(), false);
    }

    @Test
    void getCastMember_ReturnsDetails() {
        when(castMemberRepository.findDetailedByImdbId("nm0000158")).thenReturn(entity);
        CastMember result = castService.getCastMember("nm0000158");
        assertThat(result).isNotNull();
        assertThat(result.name()).isEqualTo("Tom Hanks");
    }

    @Test
    void getCastMember_ReturnsNull_ForBlankId() {
        CastMember result = castService.getCastMember("");
        assertThat(result).isNull();
    }

    @Test
    void search_ReturnsCastMembers() {
        Page<CastMemberEntity> page = new PageImpl<>(List.of(entity));
        when(castMemberRepository.findByNameContainingIgnoreCase(eq("Tom"), any(Pageable.class))).thenReturn(page);

        List<CastMember> result = castService.search("Tom", 0, 10, "name", "asc");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Tom Hanks");
    }

    @Test
    void search_ReturnsAll_ForBlankName() {
        Page<CastMemberEntity> page = new PageImpl<>(List.of(entity));
        when(castMemberRepository.findAll(any(Pageable.class))).thenReturn(page);

        List<CastMember> result = castService.search("", 0, 10, "name", "asc");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Tom Hanks");
    }

    @Test
    void markFavourite_UpdatesStatus() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        castService.markFavourite("nm0000158");
        assertThat(entity.isFavourite()).isTrue();
        verify(castMemberRepository).save(entity);
    }

    @Test
    void unmarkFavourite_UpdatesStatus() {
        entity.setFavourite(true);
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        castService.unmarkFavourite("nm0000158");
        assertThat(entity.isFavourite()).isFalse();
        verify(castMemberRepository).save(entity);
    }

    @Test
    void getFavouriteCastMembers_ReturnsList() {
        entity.setFavourite(true);
        when(castMemberRepository.findByFavouriteTrue()).thenReturn(List.of(entity));

        List<CastMember> result = castService.getFavouriteCastMembers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).favourite()).isTrue();
    }

    @Test
    void getOrCreateCastMember_CreatesNew() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(null);
        when(castMemberRepository.saveAndFlush(any())).thenReturn(entity);

        CastMemberEntity result = castService.getOrCreateCastMember(dto);

        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Tom Hanks");
        verify(castMemberRepository).saveAndFlush(any());
    }

    @Test
    void getOrCreateCastMember_ReturnsExisting() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);

        CastMemberEntity result = castService.getOrCreateCastMember(dto);

        assertThat(result).isSameAs(entity);
        verify(castMemberRepository, never()).save(any());
        verify(castMemberRepository, never()).saveAndFlush(any());
    }

    @Test
    void save_CreatesNew() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(null);
        
        castService.save(dto);

        verify(castMemberRepository).save(any(CastMemberEntity.class));
    }

    @Test
    void save_UpdatesExistingWithPhoto() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        CastPhoto photo = new CastPhoto(1L, new byte[]{1, 2, 3}, null);
        CastMember dtoWithPhoto = new CastMember("Tom Hanks", "nm0000158", photo, Collections.emptyList(), true);

        castService.save(dtoWithPhoto);

        assertThat(entity.getPhoto()).isNotNull();
        verify(castMemberRepository).save(entity);
        verify(blobStorageService).uploadCastPhoto(eq("nm0000158"), any());
    }

    @Test
    void uploadAllCastPhotosToBlob_ProcessesAll() {
        CastPhotoEntity photoEntity = new CastPhotoEntity(new byte[]{1, 2, 3}, entity);
        entity.setPhoto(photoEntity);
        when(castMemberRepository.findAll()).thenReturn(List.of(entity));
        when(blobStorageService.uploadCastPhoto(anyString(), any())).thenReturn(true);

        int[] result = castService.uploadAllCastPhotosToBlob();

        assertThat(result).containsExactly(1, 0, 0);
        verify(blobStorageService).uploadCastPhoto("nm0000158", photoEntity.getImage());
    }

    @Test
    void uploadAllCastPhotosToBlob_HandlesNullPhoto() {
        entity.setPhoto(null);
        when(castMemberRepository.findAll()).thenReturn(List.of(entity));

        int[] result = castService.uploadAllCastPhotosToBlob();

        assertThat(result).containsExactly(0, 1, 0);
        verify(blobStorageService, never()).uploadCastPhoto(anyString(), any());
    }

    @Test
    void uploadAllCastPhotosToBlob_HandlesUploadFailure() {
        CastPhotoEntity photoEntity = new CastPhotoEntity(new byte[]{1, 2, 3}, entity);
        entity.setPhoto(photoEntity);
        when(castMemberRepository.findAll()).thenReturn(List.of(entity));
        when(blobStorageService.uploadCastPhoto(anyString(), any())).thenReturn(false);

        int[] result = castService.uploadAllCastPhotosToBlob();

        assertThat(result).containsExactly(0, 0, 1);
    }

    @Test
    void uploadAllCastPhotosToBlob_NullBlobService() {
        org.springframework.test.util.ReflectionTestUtils.setField(castService, "blobStorageService", null);
        int[] result = castService.uploadAllCastPhotosToBlob();
        assertThat(result).containsExactly(0, 0, 0);
    }

    @Test
    void getCastMemberDetails_EntityNotFound() {
        when(castMemberRepository.findDetailedByImdbId("unknown")).thenReturn(null);
        CastMember result = castService.getCastMember("unknown");
        assertThat(result).isNull();
    }

    @Test
    void updateFavourite_BlankImdbId() {
        castService.updateFavourite("", true);
        verify(castMemberRepository, never()).findByImdbId(anyString());
    }

    @Test
    void getOrCreateCastMember_NullOrBlank() {
        assertThat(castService.getOrCreateCastMember(null)).isNull();
        assertThat(castService.getOrCreateCastMember(new CastMember("Tom", "", null, Collections.emptyList(), false))).isNull();
    }

    @Test
    void getOrCreateCastMember_UpdatesExistingFields() {
        CastMember updateDto = new CastMember("Tom Hanks Updated", "nm0000158", new CastPhoto(1L, new byte[]{1,2}, null), Collections.emptyList(), false);
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        when(castMemberRepository.save(any(CastMemberEntity.class))).thenReturn(entity);

        castService.getOrCreateCastMember(updateDto);

        assertThat(entity.getName()).isEqualTo("Tom Hanks Updated");
        assertThat(entity.getPhoto()).isNotNull();
        verify(castMemberRepository).save(entity);
        verify(blobStorageService).uploadCastPhoto(eq("nm0000158"), any());
    }

    @Test
    void save_NullOrBlank() {
        castService.save(null);
        castService.save(new CastMember("Tom", "", null, Collections.emptyList(), false));
        verify(castMemberRepository, never()).save(any());
    }

    @Test
    void save_UpdatesExistingPhoto() {
        CastPhotoEntity existingPhoto = new CastPhotoEntity(new byte[]{0}, entity);
        entity.setPhoto(existingPhoto);
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        CastPhoto newPhoto = new CastPhoto(1L, new byte[]{1,2}, null);
        CastMember updateDto = new CastMember("Tom", "nm0000158", newPhoto, Collections.emptyList(), false);

        castService.save(updateDto);

        assertThat(existingPhoto.getImage()).isEqualTo(new byte[]{1,2});
        verify(castMemberRepository).save(entity);
    }

    @Test
    void save_ThrowsException() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenThrow(new RuntimeException("DB Error"));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> castService.save(dto))
                .isInstanceOf(RuntimeException.class);
    }

    @Test
    void uploadPhotoToBlob_HandlesException() {
        when(castMemberRepository.findByImdbId("nm0000158")).thenReturn(entity);
        doThrow(new RuntimeException("Upload failed")).when(blobStorageService).uploadCastPhoto(anyString(), any());
        
        CastPhoto newPhoto = new CastPhoto(1L, new byte[]{1}, null);
        castService.save(new CastMember("Tom", "nm0000158", newPhoto, Collections.emptyList(), false));

        // It should swallow the exception and not propagate it to save()
        verify(castMemberRepository).save(entity);
    }
}
