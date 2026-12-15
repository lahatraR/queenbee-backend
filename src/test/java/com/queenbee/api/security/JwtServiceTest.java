package com.queenbee.api.security;

import com.queenbee.api.common.Role;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    // Test-only key, built so secret scanners do not mistake it for a real one.
    private static final String LONG_SECRET = "test-secret-".repeat(4);

    @Test
    void generateAndExtractAccessToken_preservesClaims() {
        JwtService jwtService = new JwtService(LONG_SECRET, 900);
        UUID userId = UUID.randomUUID();

        String token = jwtService.generateAccessToken(userId, Role.COORDINATEUR, "coord@queenbee.org", true);
        AuthenticatedUser extracted = jwtService.extractUser(token);

        assertEquals(userId, extracted.id());
        assertEquals(Role.COORDINATEUR, extracted.role());
        assertEquals("coord@queenbee.org", extracted.email());
        assertTrue(extracted.mfaVerified());
        assertEquals(900L, jwtService.getAccessExpirationSeconds());
    }

    @Test
    void constructor_rejectsSecretShorterThan32Bytes() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new JwtService("short-secret", 900));
        assertTrue(error.getMessage().contains("JWT_SECRET"));
    }

    @Test
    void generateMfaChallengeToken_setsMfaVerifiedFalse() {
        JwtService jwtService = new JwtService(LONG_SECRET, 900);
        UUID userId = UUID.randomUUID();

        String token = jwtService.generateMfaChallengeToken(userId, Role.ADMINISTRATEUR, "admin@queenbee.org");
        AuthenticatedUser extracted = jwtService.extractUser(token);

        assertEquals(userId, extracted.id());
        assertEquals(Role.ADMINISTRATEUR, extracted.role());
        assertFalse(extracted.mfaVerified());
    }

    @Test
    void extractUser_expiredTokenThrowsJwtException() {
        JwtService jwtService = new JwtService(LONG_SECRET, -10);
        String token = jwtService.generateAccessToken(UUID.randomUUID(), Role.APICULTEUR, "api@queenbee.org", false);

        assertThrows(JwtException.class, () -> jwtService.extractUser(token));
    }

    @Test
    void extractUser_tamperedTokenThrowsJwtException() {
        JwtService jwtService = new JwtService(LONG_SECRET, 900);
        String token = jwtService.generateAccessToken(UUID.randomUUID(), Role.APICULTEUR, "api@queenbee.org", false);
        String tampered = token.substring(0, token.length() - 4) + "xxxx";

        assertThrows(JwtException.class, () -> jwtService.extractUser(tampered));
    }
}
