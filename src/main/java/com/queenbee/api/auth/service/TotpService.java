package com.queenbee.api.auth.service;

import com.queenbee.api.security.Secrets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;

/**
 * RFC 6238 TOTP verification (HMAC-SHA1, 6 digits, 30s step) and AES-256-GCM secret encryption.
 */
@Service
public class TotpService {

    private static final int TIME_STEP_SECONDS = 30;
    private static final int CODE_DIGITS = 6;
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final String BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    private final SecretKey aesKey;
    private final SecureRandom secureRandom = new SecureRandom();

    public TotpService(
            @Value("${queenbee.mfa.encryption-key}") String encryptionKey
    ) {
        Secrets.requireStrong(encryptionKey, "MFA_ENCRYPTION_KEY");
        this.aesKey = new SecretKeySpec(sha256(encryptionKey), "AES");
    }

    public String encryptSecret(String base32Secret) {
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(base32Secret.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return Base64.getEncoder().encodeToString(combined);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to encrypt TOTP secret", e);
        }
    }

    public String decryptSecret(String encryptedSecret) {
        try {
            byte[] combined = Base64.getDecoder().decode(encryptedSecret);
            if (combined.length <= GCM_IV_LENGTH) {
                throw new IllegalArgumentException("Malformed encrypted TOTP secret");
            }
            byte[] iv = new byte[GCM_IV_LENGTH];
            byte[] ciphertext = new byte[combined.length - GCM_IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, GCM_IV_LENGTH);
            System.arraycopy(combined, GCM_IV_LENGTH, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, aesKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plaintext = cipher.doFinal(ciphertext);
            return new String(plaintext, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Failed to decrypt TOTP secret", e);
        }
    }

    public boolean verifyCode(String encryptedSecret, String code) {
        return verifyCode(encryptedSecret, code, Instant.now());
    }

    public boolean verifyCode(String encryptedSecret, String code, Instant at) {
        if (encryptedSecret == null || code == null || !code.matches("\\d{6}")) {
            return false;
        }
        String base32Secret = decryptSecret(encryptedSecret);
        byte[] secretBytes = decodeBase32(base32Secret);
        long currentStep = at.getEpochSecond() / TIME_STEP_SECONDS;
        byte[] providedBytes = code.getBytes(StandardCharsets.UTF_8);
        for (long offset = -1; offset <= 1; offset++) {
            String expected = generateCodeForStep(secretBytes, currentStep + offset);
            if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), providedBytes)) {
                return true;
            }
        }
        return false;
    }

    public String generateCode(String base32Secret, Instant at) {
        byte[] secretBytes = decodeBase32(base32Secret);
        long step = at.getEpochSecond() / TIME_STEP_SECONDS;
        return generateCodeForStep(secretBytes, step);
    }

    private static String generateCodeForStep(byte[] secretBytes, long step) {
        try {
            byte[] data = ByteBuffer.allocate(8).putLong(step).array();
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA1"));
            byte[] hash = mac.doFinal(data);
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24)
                    | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8)
                    | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, CODE_DIGITS);
            return String.format("%0" + CODE_DIGITS + "d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Failed to compute TOTP code", e);
        }
    }

    private static byte[] decodeBase32(String input) {
        String normalized = input.trim().replace("=", "").replace(" ", "").toUpperCase();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Empty Base32 secret");
        }
        byte[] output = new byte[normalized.length() * 5 / 8];
        int buffer = 0;
        int bitsLeft = 0;
        int index = 0;
        for (int i = 0; i < normalized.length(); i++) {
            int val = BASE32_ALPHABET.indexOf(normalized.charAt(i));
            if (val < 0) {
                throw new IllegalArgumentException("Invalid Base32 character: " + normalized.charAt(i));
            }
            buffer = (buffer << 5) | val;
            bitsLeft += 5;
            if (bitsLeft >= 8) {
                output[index++] = (byte) ((buffer >> (bitsLeft - 8)) & 0xFF);
                bitsLeft -= 8;
            }
        }
        return output;
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
