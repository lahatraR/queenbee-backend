package com.queenbee.api.security;

import com.queenbee.api.common.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Service for issuing and validating HMAC-SHA256 JWT access and MFA tokens using jjwt 0.12.x.
 */
@Service
public class JwtService {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_MFA_VERIFIED = "mfaVerified";

    private static final long MFA_TOKEN_EXPIRATION_SECONDS = 300L;

    private final SecretKey signingKey;
    private final long accessExpirationSeconds;

    public JwtService(
            @Value("${queenbee.jwt.secret:change-me-with-a-long-random-value-at-least-32-bytes}") String secret,
            @Value("${queenbee.jwt.access-expiration-seconds:900}") long accessExpirationSeconds
    ) {
        this.signingKey = Keys.hmacShaKeyFor(deriveKeyBytes(secret));
        this.accessExpirationSeconds = accessExpirationSeconds;
    }

    public String generateAccessToken(UUID userId, Role role, String email, boolean mfaVerified) {
        return buildToken(userId, role, email, mfaVerified, accessExpirationSeconds);
    }

    public String generateMfaChallengeToken(UUID userId, Role role, String email) {
        return buildToken(userId, role, email, false, MFA_TOKEN_EXPIRATION_SECONDS);
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public AuthenticatedUser extractUser(String token) {
        Claims claims = parseAndValidate(token);
        UUID userId = UUID.fromString(claims.getSubject());
        Role role = Role.valueOf(claims.get(CLAIM_ROLE, String.class));
        String email = claims.get(CLAIM_EMAIL, String.class);
        boolean mfaVerified = Boolean.TRUE.equals(claims.get(CLAIM_MFA_VERIFIED, Boolean.class));
        return new AuthenticatedUser(userId, role, email, mfaVerified, true);
    }

    public long getAccessExpirationSeconds() {
        return accessExpirationSeconds;
    }

    private String buildToken(UUID userId, Role role, String email, boolean mfaVerified, long ttlSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(CLAIM_ROLE, role.name())
                .claim(CLAIM_EMAIL, email)
                .claim(CLAIM_MFA_VERIFIED, mfaVerified)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(signingKey)
                .compact();
    }

    private static byte[] deriveKeyBytes(String secret) {
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        if (raw.length >= 32) {
            return raw;
        }
        try {
            return MessageDigest.getInstance("SHA-256").digest(raw);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
