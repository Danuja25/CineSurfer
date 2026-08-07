package org.danuja25.cinesurfer.service;

import org.danuja25.cinesurfer.dataaccess.model.upcomingrelease.UpcomingReleaseRepository;
import org.danuja25.cinesurfer.datatransfer.UpcomingReleaseDto;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Read-only service for fetching upcoming releases to display in the Flutter app.
 * <p>
 * The actual syncing/discovery of these releases is handled by the
 * standalone {@code release-scout} microservice.
 */
@Service
public class UpcomingReleaseService {

    private final UpcomingReleaseRepository repository;

    public UpcomingReleaseService(UpcomingReleaseRepository repository) {
        this.repository = repository;
    }

    /**
     * Get all upcoming and missing releases, sorted by release date.
     */
    public List<UpcomingReleaseDto> getAllReleases() {
        return repository.findAllByOrderByReleaseDateAsc().stream()
                .map(this::toDto)
                .toList();
    }

    /**
     * Get upcoming and missing releases filtered by source type
     * (e.g., "COLLECTION" or "CAST_MEMBER").
     */
    public List<UpcomingReleaseDto> getReleasesBySourceType(String sourceType) {
        return repository.findBySourceTypeOrderByReleaseDateAsc(sourceType).stream()
                .map(this::toDto)
                .toList();
    }

    private UpcomingReleaseDto toDto(org.danuja25.cinesurfer.dataaccess.model.upcomingrelease.UpcomingReleaseEntity entity) {
        return new UpcomingReleaseDto(
                entity.getId(),
                entity.getTmdbId(),
                entity.getTitle(),
                entity.getReleaseDate(),
                entity.getPosterPath(),
                entity.getOverview(),
                entity.getSourceType(),
                entity.getSourceName(),
                entity.getStatus(),
                entity.getSyncedAt()
        );
    }
}
