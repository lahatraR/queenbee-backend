package com.queenbee.api.common;

/**
 * Exception thrown on state conflicts (duplicate unique keys, optimistic locking / version mismatch).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }

    public ConflictException(String message, Throwable cause) {
        super(message, cause);
    }
}
