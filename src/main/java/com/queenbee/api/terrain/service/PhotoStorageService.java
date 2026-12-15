package com.queenbee.api.terrain.service;

import java.time.Instant;
import java.util.UUID;

/**
 * Object storage abstraction for inspection photos (MinIO/S3 HTTP with local-disk fallback).
 */
public interface PhotoStorageService {

    StoredPhoto store(UUID visitId, String originalFilename, String contentType, byte[] content);

    byte[] load(String storageKey);

    void delete(String storageKey);

    record StoredPhoto(String storageKey, int sizeBytes, Instant uploadedAt) {
    }
}
