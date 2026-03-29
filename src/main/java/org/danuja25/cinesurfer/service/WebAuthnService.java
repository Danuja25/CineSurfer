package org.danuja25.cinesurfer.service;

import com.webauthn4j.WebAuthnManager;
import com.webauthn4j.authenticator.Authenticator;
import com.webauthn4j.authenticator.AuthenticatorImpl;
import com.webauthn4j.converter.AttestedCredentialDataConverter;
import com.webauthn4j.converter.util.ObjectConverter;
import com.webauthn4j.data.*;
import com.webauthn4j.data.attestation.AttestationObject;
import com.webauthn4j.data.attestation.authenticator.AttestedCredentialData;
import com.webauthn4j.data.attestation.authenticator.COSEKey;
import com.webauthn4j.data.attestation.statement.COSEAlgorithmIdentifier;
import com.webauthn4j.data.client.Origin;
import com.webauthn4j.data.client.challenge.Challenge;
import com.webauthn4j.data.client.challenge.DefaultChallenge;
import com.webauthn4j.server.ServerProperty;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.danuja25.cinesurfer.config.WebAuthnProperties;
import org.danuja25.cinesurfer.dataaccess.model.passkey.PasskeyCredentialEntity;
import org.danuja25.cinesurfer.dataaccess.model.passkey.PasskeyCredentialRepository;
import org.danuja25.cinesurfer.dataaccess.model.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for handling WebAuthn/Passkey registration and authentication.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebAuthnService {

        private final WebAuthnProperties webAuthnProperties;
        private final PasskeyCredentialRepository passkeyRepository;
        private final UserRepository userRepository;

        private final WebAuthnManager webAuthnManager = WebAuthnManager.createNonStrictWebAuthnManager();
        private final ObjectConverter objectConverter = new ObjectConverter();
        private final AttestedCredentialDataConverter credentialDataConverter = new AttestedCredentialDataConverter(
                        objectConverter);
        private final SecureRandom secureRandom = new SecureRandom();

        // Temporary storage for challenges (in production, use Redis or similar)
        private final Map<String, ChallengeData> pendingChallenges = new ConcurrentHashMap<>();

        /**
         * Generate registration options for a user.
         */
        public RegistrationOptionsResponse generateRegistrationOptions(Long userId, String username,
                        String displayName) {
                // Generate a random challenge
                byte[] challengeBytes = new byte[32];
                secureRandom.nextBytes(challengeBytes);
                String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);

                // Generate user handle
                byte[] userHandle = new byte[32];
                secureRandom.nextBytes(userHandle);
                String userHandleBase64 = Base64.getUrlEncoder().withoutPadding().encodeToString(userHandle);

                // Get existing credentials to exclude
                List<PasskeyCredentialEntity> existingCredentials = passkeyRepository.findAllByUserId(userId);
                List<Map<String, Object>> excludeCredentials = existingCredentials.stream()
                                .map(cred -> Map.<String, Object>of(
                                                "type", "public-key",
                                                "id",
                                                Base64.getUrlEncoder().withoutPadding()
                                                                .encodeToString(cred.getCredentialId())))
                                .toList();

                // Store challenge for verification
                pendingChallenges.put(challenge, new ChallengeData(
                                userId, username, challengeBytes, userHandle, ChallengeType.REGISTRATION));

                // Build response
                return RegistrationOptionsResponse.builder()
                                .challenge(challenge)
                                .rp(Map.of(
                                                "id", webAuthnProperties.getRpId(),
                                                "name", webAuthnProperties.getRpName()))
                                .user(Map.of(
                                                "id", userHandleBase64,
                                                "name", username,
                                                "displayName", displayName != null ? displayName : username))
                                .pubKeyCredParams(List.of(
                                                Map.of("type", "public-key", "alg", -7), // ES256
                                                Map.of("type", "public-key", "alg", -257) // RS256
                                ))
                                .timeout(webAuthnProperties.getTimeout())
                                .excludeCredentials(excludeCredentials)
                                .authenticatorSelection(Map.of(
                                                "residentKey", "preferred",
                                                "userVerification", "preferred"))
                                .attestation("none")
                                .build();
        }

        /**
         * Verify registration and store the credential.
         */
        @Transactional
        public PasskeyCredentialEntity verifyRegistration(
                        String challengeBase64,
                        String credentialIdBase64,
                        String attestationObjectBase64,
                        String clientDataJSONBase64,
                        String displayName,
                        List<String> transports) {

                ChallengeData challengeData = pendingChallenges.remove(challengeBase64);
                if (challengeData == null || challengeData.type != ChallengeType.REGISTRATION) {
                        throw new IllegalArgumentException("Invalid or expired challenge");
                }

                try {
                        byte[] credentialId = Base64.getUrlDecoder().decode(credentialIdBase64);
                        byte[] attestationObject = Base64.getUrlDecoder().decode(attestationObjectBase64);
                        byte[] clientDataJSON = Base64.getUrlDecoder().decode(clientDataJSONBase64);

                        Origin origin = new Origin(webAuthnProperties.getOrigin());
                        Challenge challenge = new DefaultChallenge(challengeData.challengeBytes);
                        ServerProperty serverProperty = new ServerProperty(
                                        origin,
                                        webAuthnProperties.getRpId(),
                                        challenge,
                                        null // token binding
                        );

                        RegistrationRequest registrationRequest = new RegistrationRequest(
                                        attestationObject,
                                        clientDataJSON);

                        RegistrationParameters registrationParameters = new RegistrationParameters(
                                        serverProperty,
                                        null, // pubKeyCredParams
                                        false // userVerificationRequired
                        );

                        RegistrationData registrationData = webAuthnManager.parse(registrationRequest);
                        webAuthnManager.verify(registrationData, registrationParameters);

                        // Extract credential data
                        AttestationObject attestation = registrationData.getAttestationObject();
                        AttestedCredentialData credData = attestation.getAuthenticatorData()
                                        .getAttestedCredentialData();
                        COSEKey coseKey = credData.getCOSEKey();

                        // Serialize the credential data
                        byte[] publicKeyCose = credentialDataConverter.convert(credData);

                        // Create and save entity
                        PasskeyCredentialEntity entity = new PasskeyCredentialEntity(
                                        credentialId,
                                        challengeData.userId,
                                        publicKeyCose,
                                        attestation.getAuthenticatorData().getSignCount());
                        entity.setDisplayName(displayName);
                        entity.setAaguid(credData.getAaguid().toString());
                        if (transports != null && !transports.isEmpty()) {
                                entity.setTransports(String.join(",", transports));
                        }

                        PasskeyCredentialEntity saved = passkeyRepository.save(entity);
                        log.info("Registered new passkey for user {}: credentialId={}",
                                        challengeData.userId, credentialIdBase64);
                        return saved;

                } catch (Exception e) {
                        log.error("WebAuthn registration validation failed", e);
                        throw new IllegalArgumentException("Registration validation failed: " + e.getMessage());
                }
        }

        /**
         * Generate authentication options.
         */
        public AuthenticationOptionsResponse generateAuthenticationOptions(String username) {
                // Generate a random challenge
                byte[] challengeBytes = new byte[32];
                secureRandom.nextBytes(challengeBytes);
                String challenge = Base64.getUrlEncoder().withoutPadding().encodeToString(challengeBytes);

                List<Map<String, Object>> allowCredentials = new ArrayList<>();

                // If username provided, get their credentials
                if (username != null && !username.isBlank()) {
                        userRepository.findByUsername(username).ifPresent(user -> {
                                List<PasskeyCredentialEntity> credentials = passkeyRepository
                                                .findAllByUserId(user.getId());
                                for (PasskeyCredentialEntity cred : credentials) {
                                        Map<String, Object> credMap = new HashMap<>();
                                        credMap.put("type", "public-key");
                                        credMap.put("id", Base64.getUrlEncoder().withoutPadding()
                                                        .encodeToString(cred.getCredentialId()));
                                        if (cred.getTransports() != null && !cred.getTransports().isBlank()) {
                                                credMap.put("transports",
                                                                Arrays.asList(cred.getTransports().split(",")));
                                        }
                                        allowCredentials.add(credMap);
                                }
                        });
                }

                // Store challenge for verification
                pendingChallenges.put(challenge, new ChallengeData(
                                null, username, challengeBytes, null, ChallengeType.AUTHENTICATION));

                return AuthenticationOptionsResponse.builder()
                                .challenge(challenge)
                                .timeout(webAuthnProperties.getTimeout())
                                .rpId(webAuthnProperties.getRpId())
                                .allowCredentials(allowCredentials.isEmpty() ? null : allowCredentials)
                                .userVerification("preferred")
                                .build();
        }

        /**
         * Verify authentication and return user info.
         */
        @Transactional
        public AuthenticationResult verifyAuthentication(
                        String challengeBase64,
                        String credentialIdBase64,
                        String authenticatorDataBase64,
                        String clientDataJSONBase64,
                        String signatureBase64,
                        String userHandleBase64) {

                ChallengeData challengeData = pendingChallenges.remove(challengeBase64);
                if (challengeData == null || challengeData.type != ChallengeType.AUTHENTICATION) {
                        throw new IllegalArgumentException("Invalid or expired challenge");
                }

                try {
                        byte[] credentialId = Base64.getUrlDecoder().decode(credentialIdBase64);
                        byte[] authenticatorData = Base64.getUrlDecoder().decode(authenticatorDataBase64);
                        byte[] clientDataJSON = Base64.getUrlDecoder().decode(clientDataJSONBase64);
                        byte[] signature = Base64.getUrlDecoder().decode(signatureBase64);

                        // Find the credential
                        PasskeyCredentialEntity credential = passkeyRepository.findByCredentialId(credentialId)
                                        .orElseThrow(() -> new IllegalArgumentException("Credential not found"));

                        // Reconstruct the authenticator
                        AttestedCredentialData credData = credentialDataConverter
                                        .convert(credential.getPublicKeyCose());
                        Authenticator authenticator = new AuthenticatorImpl(
                                        credData,
                                        null, // attestation statement
                                        credential.getSignCount());

                        Origin origin = new Origin(webAuthnProperties.getOrigin());
                        Challenge challenge = new DefaultChallenge(challengeData.challengeBytes);
                        ServerProperty serverProperty = new ServerProperty(
                                        origin,
                                        webAuthnProperties.getRpId(),
                                        challenge,
                                        null);

                        AuthenticationRequest authRequest = new AuthenticationRequest(
                                        credentialId,
                                        null, // userHandle
                                        authenticatorData,
                                        clientDataJSON,
                                        null, // clientExtensionsJSON
                                        signature);

                        AuthenticationParameters authParams = new AuthenticationParameters(
                                        serverProperty,
                                        authenticator,
                                        null, // allowCredentials
                                        false // userVerificationRequired
                        );

                        AuthenticationData authData = webAuthnManager.parse(authRequest);
                        webAuthnManager.verify(authData, authParams);

                        // Update sign count
                        credential.setSignCount(authData.getAuthenticatorData().getSignCount());
                        credential.setLastUsedAt(LocalDateTime.now());
                        passkeyRepository.save(credential);

                        // Get user info
                        var user = userRepository.findById(credential.getUserId())
                                        .orElseThrow(() -> new IllegalArgumentException("User not found"));

                        log.info("Passkey authentication successful for user: {}", user.getUsername());

                        return new AuthenticationResult(
                                        user.getId(),
                                        user.getKeycloakId(),
                                        user.getUsername(),
                                        user.getEmail(),
                                        List.of("ROLE_USER") // Default role for passkey auth
                        );

                } catch (Exception e) {
                        log.error("WebAuthn authentication validation failed", e);
                        throw new IllegalArgumentException("Authentication validation failed: " + e.getMessage());
                }
        }

        /**
         * Get all passkeys for a user.
         */
        public List<PasskeyInfo> getUserPasskeys(Long userId) {
                return passkeyRepository.findAllByUserId(userId).stream()
                                .map(entity -> new PasskeyInfo(
                                                entity.getId(),
                                                entity.getDisplayName(),
                                                entity.getCreatedAt(),
                                                entity.getLastUsedAt(),
                                                entity.getAaguid()))
                                .toList();
        }

        /**
         * Delete a passkey.
         */
        @Transactional
        public void deletePasskey(Long userId, Long credentialId) {
                if (!passkeyRepository.existsByIdAndUserId(credentialId, userId)) {
                        throw new IllegalArgumentException("Credential not found or not owned by user");
                }
                passkeyRepository.deleteByIdAndUserId(credentialId, userId);
                log.info("Deleted passkey {} for user {}", credentialId, userId);
        }

        // Helper classes
        private enum ChallengeType {
                REGISTRATION, AUTHENTICATION
        }

        private record ChallengeData(
                        Long userId,
                        String username,
                        byte[] challengeBytes,
                        byte[] userHandle,
                        ChallengeType type) {
        }

        public record AuthenticationResult(
                        Long userId,
                        String keycloakId,
                        String username,
                        String email,
                        List<String> roles) {
        }

        public record PasskeyInfo(
                        Long id,
                        String displayName,
                        LocalDateTime createdAt,
                        LocalDateTime lastUsedAt,
                        String aaguid) {
        }

        @lombok.Builder
        public record RegistrationOptionsResponse(
                        String challenge,
                        Map<String, Object> rp,
                        Map<String, Object> user,
                        List<Map<String, Object>> pubKeyCredParams,
                        long timeout,
                        List<Map<String, Object>> excludeCredentials,
                        Map<String, Object> authenticatorSelection,
                        String attestation) {
        }

        @lombok.Builder
        public record AuthenticationOptionsResponse(
                        String challenge,
                        long timeout,
                        String rpId,
                        List<Map<String, Object>> allowCredentials,
                        String userVerification) {
        }
}
