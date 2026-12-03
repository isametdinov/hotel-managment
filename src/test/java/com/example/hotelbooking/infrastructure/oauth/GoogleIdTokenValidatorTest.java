package com.example.hotelbooking.infrastructure.oauth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GoogleIdTokenValidatorTest {

    private static final String CLIENT_ID = "desktop-client.apps.googleusercontent.com";
    private static final String NONCE = "nonce-from-the-login-request";
    private RSAKey key;
    private GoogleIdTokenValidator validator;

    @BeforeEach
    void setUp() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("test-key").generate();
        validator = new GoogleIdTokenValidator();
    }

    @Test
    void acceptsValidSignatureAndRequiredGoogleClaims() throws Exception {
        var identity = validator.validate(token(key, "https://accounts.google.com", CLIENT_ID,
                        NONCE, Instant.now().plusSeconds(120), true),
                CLIENT_ID, NONCE, new JWKSet(key.toPublicJWK()));

        assertEquals("google-subject", identity.subject());
        assertEquals("guest@example.com", identity.email());
        assertEquals("LaQue", identity.firstName());
    }

    @Test
    void rejectsWrongNonceAudienceIssuerExpiredUnverifiedAndInvalidSignature() throws Exception {
        JWKSet keys = new JWKSet(key.toPublicJWK());
        assertInvalid(token(key, "https://accounts.google.com", CLIENT_ID,
                "different-nonce", Instant.now().plusSeconds(120), true), CLIENT_ID, NONCE, keys);
        assertInvalid(token(key, "https://accounts.google.com", "other-client",
                NONCE, Instant.now().plusSeconds(120), true), CLIENT_ID, NONCE, keys);
        assertInvalid(token(key, "https://attacker.example", CLIENT_ID,
                NONCE, Instant.now().plusSeconds(120), true), CLIENT_ID, NONCE, keys);
        assertInvalid(token(key, "https://accounts.google.com", CLIENT_ID,
                NONCE, Instant.now().minusSeconds(1), true), CLIENT_ID, NONCE, keys);
        assertInvalid(token(key, "https://accounts.google.com", CLIENT_ID,
                NONCE, Instant.now().plusSeconds(120), false), CLIENT_ID, NONCE, keys);
        RSAKey otherKey = new RSAKeyGenerator(2048).keyID("other-key").generate();
        assertInvalid(token(otherKey, "https://accounts.google.com", CLIENT_ID,
                NONCE, Instant.now().plusSeconds(120), true), CLIENT_ID, NONCE, keys);
    }

    @Test
    void validatesOAuthStateWithoutAcceptingMissingOrMismatchedValues() {
        assertTrue(GoogleOAuthService.validState("state-value", "state-value"));
        assertFalse(GoogleOAuthService.validState("state-value", "other-value"));
        assertFalse(GoogleOAuthService.validState("state-value", null));
    }

    private void assertInvalid(String token, String audience, String nonce, JWKSet keys) {
        assertThrows(IOException.class, () -> validator.validate(token, audience, nonce, keys));
    }

    private static String token(RSAKey signingKey, String issuer, String audience, String nonce,
                                Instant expiration, boolean emailVerified) throws Exception {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .audience(List.of(audience))
                .subject("google-subject")
                .expirationTime(Date.from(expiration))
                .claim("nonce", nonce)
                .claim("email_verified", emailVerified)
                .claim("email", "guest@example.com")
                .claim("given_name", "LaQue")
                .claim("family_name", "Guest")
                .build();
        SignedJWT signed = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(signingKey.getKeyID()).build(), claims);
        signed.sign(new RSASSASigner(signingKey));
        return signed.serialize();
    }
}
