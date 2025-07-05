package org.danuja25.cinesurfer.security;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.JWSSigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import java.util.Date;

/**
 * Utility class for creating JSON Web Tokens.
 */
public class TokenFactory {

    private TokenFactory() {
    }

    /**
     * Generates a signed JWT for the given user.
     *
     * @param userKey user identifier
     * @param secret  HMAC secret used for signing
     * @param expirationMillis expiration in milliseconds
     * @return serialized JWT string
     */
    public static String generateToken(String userKey, String secret, long expirationMillis) {
        try {
            JWSSigner signer = new MACSigner(secret.getBytes());
            Date now = new Date();
            Date expiry = new Date(now.getTime() + expirationMillis);

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(userKey)
                    .issueTime(now)
                    .expirationTime(expiry)
                    .build();

            SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
            jwt.sign(signer);
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new RuntimeException("Unable to create token", e);
        }
    }
}

