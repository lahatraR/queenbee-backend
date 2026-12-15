package com.queenbee.api.auth;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.queenbee.api.auth.service.TotpService;

class TotpServiceTest {

    private final TotpService totpService = new TotpService("queenbee-test-mfa-encryption-key-32-bytes");

    @Test
    void constructor_rejectsKeyShorterThan32Bytes() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new TotpService("short-key"));
        assertTrue(error.getMessage().contains("MFA_ENCRYPTION_KEY"));
    }

    @Test
    void encryptAndDecryptSecret_roundTrip() {
        String secret = "JBSWY3DPEHPK3PXP";
        String encrypted = totpService.encryptSecret(secret);

        assertNotEquals(secret, encrypted);
        assertEquals(secret, totpService.decryptSecret(encrypted));
    }

    @Test
    void verifyCode_acceptsCurrentAndAdjacentWindowCodes() {
        String secret = "JBSWY3DPEHPK3PXP";
        String encrypted = totpService.encryptSecret(secret);
        Instant now = Instant.parse("2026-01-15T10:00:00Z");

        String currentCode = totpService.generateCode(secret, now);
        String previousWindowCode = totpService.generateCode(secret, now.minusSeconds(30));

        assertTrue(totpService.verifyCode(encrypted, currentCode, now));
        assertTrue(totpService.verifyCode(encrypted, previousWindowCode, now));
    }

    @Test
    void verifyCode_rejectsWrongOrMalformedCodes() {
        String encrypted = totpService.encryptSecret("JBSWY3DPEHPK3PXP");
        Instant now = Instant.parse("2026-01-15T10:00:00Z");

        assertFalse(totpService.verifyCode(encrypted, "000000", now));
        assertFalse(totpService.verifyCode(encrypted, "abc", now));
        assertFalse(totpService.verifyCode(encrypted, null, now));
        assertFalse(totpService.verifyCode(null, "123456", now));
    }
}
