package org.danuja25.cinesurfer.dataaccess.model.passkey;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing PasskeyCredential entities.
 */
@Repository
public interface PasskeyCredentialRepository extends JpaRepository<PasskeyCredentialEntity, Long> {

    /**
     * Find a credential by its WebAuthn credential ID.
     */
    Optional<PasskeyCredentialEntity> findByCredentialId(byte[] credentialId);

    /**
     * Find all credentials belonging to a user.
     */
    List<PasskeyCredentialEntity> findAllByUserId(Long userId);

    /**
     * Delete a specific credential for a user.
     */
    void deleteByIdAndUserId(Long id, Long userId);

    /**
     * Check if a credential exists for a user.
     */
    boolean existsByIdAndUserId(Long id, Long userId);
}
