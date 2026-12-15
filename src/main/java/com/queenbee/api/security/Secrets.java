package com.queenbee.api.security;

import java.nio.charset.StandardCharsets;

/**
 * Startup checks for cryptographic secrets, so that a missing or weak value
 * stops the application instead of silently weakening security.
 */
public final class Secrets {

    /** HMAC-SHA and AES-256 both need at least 256 bits of key material. */
    public static final int MIN_BYTES = 32;

    private Secrets() {
    }

    /**
     * Returns the secret as bytes, or fails if it is shorter than {@link #MIN_BYTES}.
     *
     * @param envVariable the environment variable to name in the error, e.g. {@code JWT_SECRET}
     */
    public static byte[] requireStrong(String secret, String envVariable) {
        byte[] bytes = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_BYTES) {
            throw new IllegalStateException(envVariable + " must be at least " + MIN_BYTES
                    + " bytes long; generate one with: openssl rand -base64 48");
        }
        return bytes;
    }
}
