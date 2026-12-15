package com.queenbee.api.auth.service;

import org.springframework.security.authentication.LockedException;

import java.time.Instant;

/**
 * The account is locked after too many failed attempts. Carries the unlock time
 * so clients can tell the user when to try again.
 */
public class AccountLockedException extends LockedException {

    private final transient Instant lockedUntil;

    public AccountLockedException(Instant lockedUntil) {
        super("Account is temporarily locked");
        this.lockedUntil = lockedUntil;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }
}
