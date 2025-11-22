package org.danuja25.cinesurfer.service;

import jakarta.persistence.PersistenceException;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyEntity;
import org.danuja25.cinesurfer.dataaccess.model.relevancy.RelevancyRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class RelevancyPersistenceService {

    private final RelevancyRepository relevancyRepository;

    public RelevancyPersistenceService(RelevancyRepository relevancyRepository) {
        this.relevancyRepository = relevancyRepository;
    }

    /**
     * Saves a batch of relevancies in a new transaction.
     * Failures in one batch don't affect others.
     */
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            isolation = Isolation.READ_COMMITTED,
            timeout = 30,
            rollbackFor = Exception.class
    )
    public BatchSaveResult saveBatch(List<RelevancyEntity> batch) {
        if (batch == null || batch.isEmpty()) {
            return new BatchSaveResult(0, 0);
        }

        try {
            List<RelevancyEntity> saved = relevancyRepository.saveAll(batch);
            relevancyRepository.flush();

            log.debug("Successfully saved {} relevancies", saved.size());
            return new BatchSaveResult(saved.size(), 0);

        } catch (DataIntegrityViolationException e) {
            log.error("Data integrity violation saving {} relevancies", batch.size(), e);
            throw new PersistenceException("Duplicate or constraint violation", e);

        } catch (Exception e) {
            log.error("Failed to save batch of {} relevancies", batch.size(), e);
            throw new PersistenceException("Database error during batch save", e);
        }
    }

    /**
     * Deletes old relevancies for a flix in a new transaction
     */
    @Transactional(
            propagation = Propagation.REQUIRES_NEW,
            timeout = 30
    )
    public int deleteRelevanciesForFlix(long flixId) {
        try {
            List<RelevancyEntity> toDelete = relevancyRepository.findByFirst_Id(flixId);
            relevancyRepository.deleteAll(toDelete);
            log.info("Deleted {} old relevancies for flix {}", toDelete.size(), flixId);
            return toDelete.size();
        } catch (Exception e) {
            log.error("Failed to delete relevancies for flix {}", flixId, e);
            throw e;
        }
    }

    public record BatchSaveResult(int successCount, int failureCount) {}
}
