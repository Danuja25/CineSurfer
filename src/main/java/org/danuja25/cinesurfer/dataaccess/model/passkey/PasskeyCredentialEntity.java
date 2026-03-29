package org.danuja25.cinesurfer.dataaccess.model.passkey;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity representing a WebAuthn/Passkey credential.
 * Each user can have multiple passkeys registered.
 */
@Entity
@Table(name = "passkey_credentials")
@Data
@NoArgsConstructor
public class PasskeyCredentialEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * The credential ID from WebAuthn registration.
     * This is used to identify the credential during authentication.
     */
    @Column(name = "credential_id", nullable = false, unique = true, length = 1024)
    @Lob
    private byte[] credentialId;

    /**
     * The user ID this credential belongs to.
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * The COSE-encoded public key.
     */
    @Column(name = "public_key_cose", nullable = false)
    @Lob
    private byte[] publicKeyCose;

    /**
     * Signature counter for replay attack protection.
     */
    @Column(name = "sign_count", nullable = false)
    private long signCount;

    /**
     * Comma-separated list of authenticator transports (usb, nfc, ble, internal).
     */
    @Column(name = "transports")
    private String transports;

    /**
     * Authenticator Attestation GUID.
     */
    @Column(name = "aaguid", length = 36)
    private String aaguid;

    /**
     * User-friendly display name for this passkey.
     */
    @Column(name = "display_name")
    private String displayName;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public PasskeyCredentialEntity(byte[] credentialId, Long userId, byte[] publicKeyCose, long signCount) {
        this.credentialId = credentialId;
        this.userId = userId;
        this.publicKeyCose = publicKeyCose;
        this.signCount = signCount;
    }
}
