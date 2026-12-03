package com.example.hotelbooking.infrastructure.oauth;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.SignedJWT;

import java.io.IOException;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/** Verifies Google ID-token cryptography and required OIDC claims before identity use. */
public final class GoogleIdTokenValidator {

    public Identity validate(String token, String expectedAudience, String expectedNonce, JWKSet keys)
            throws IOException {
        Objects.requireNonNull(keys, "keys must not be null");
        try {
            SignedJWT signed = SignedJWT.parse(token);
            if (!JWSAlgorithm.RS256.equals(signed.getHeader().getAlgorithm())) {
                throw new IOException("Google returned an unsupported identity token signature.");
            }
            JWK jwk = keys.getKeyByKeyId(signed.getHeader().getKeyID());
            if (!(jwk instanceof RSAKey rsaKey) || !signed.verify(new RSASSAVerifier(rsaKey))) {
                throw new IOException("Google identity token signature validation failed.");
            }
            var claims = signed.getJWTClaimsSet();
            String issuer = claims.getIssuer();
            if (!"https://accounts.google.com".equals(issuer) && !"accounts.google.com".equals(issuer)) {
                throw new IOException("Google identity token issuer validation failed.");
            }
            List<String> audiences = claims.getAudience();
            if (audiences == null || !audiences.contains(expectedAudience)) {
                throw new IOException("Google identity token audience validation failed.");
            }
            Date expiration = claims.getExpirationTime();
            if (expiration == null || !expiration.toInstant().isAfter(Instant.now())) {
                throw new IOException("Google identity token has expired.");
            }
            String nonce = claims.getStringClaim("nonce");
            if (nonce == null || !java.security.MessageDigest.isEqual(
                    expectedNonce.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                    nonce.getBytes(java.nio.charset.StandardCharsets.US_ASCII))) {
                throw new IOException("Google identity token nonce validation failed.");
            }
            if (!Boolean.TRUE.equals(claims.getBooleanClaim("email_verified"))) {
                throw new IOException("Google has not verified the email address for this account.");
            }
            String subject = claims.getSubject();
            String email = claims.getStringClaim("email");
            if (subject == null || subject.isBlank() || email == null || email.isBlank()) {
                throw new IOException("Google did not return a usable account identity.");
            }
            return new Identity(subject, email, claims.getStringClaim("given_name"),
                    claims.getStringClaim("family_name"));
        } catch (java.text.ParseException | JOSEException failure) {
            throw new IOException("Google returned an invalid identity token.", failure);
        }
    }

    public record Identity(String subject, String email, String firstName, String lastName) { }
}
