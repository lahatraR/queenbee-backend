package com.queenbee.api.terrain.service;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Stores inspection photos in MinIO/S3 over HTTP and falls back to local disk when object storage is unavailable.
 */
@Service
public class MinioOrLocalPhotoStorageService implements PhotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioOrLocalPhotoStorageService.class);

    private final StorageProperties properties;
    private final HttpClient httpClient;

    public MinioOrLocalPhotoStorageService(StorageProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    @Override
    public StoredPhoto store(UUID visitId, String originalFilename, String contentType, byte[] content) {
        if (content == null || content.length == 0) {
            throw new BusinessException("Photo content must not be empty", HttpStatus.BAD_REQUEST, "EMPTY_PHOTO");
        }
        String sanitizedName = sanitizeFilename(originalFilename);
        String key = "visites/" + visitId + "/" + UUID.randomUUID() + "-" + sanitizedName;
        Instant now = Instant.now();

        if (!tryPutMinio(key, contentType, content)) {
            writeLocalFallback(key, content);
        }
        return new StoredPhoto(key, content.length, now);
    }

    @Override
    public byte[] load(String storageKey) {
        String safeKey = sanitizeKey(storageKey);
        byte[] remote = tryGetMinio(safeKey);
        if (remote != null) {
            return remote;
        }
        Path localPath = resolveLocalPath(safeKey);
        if (!Files.exists(localPath)) {
            throw new ResourceNotFoundException("Photo", safeKey);
        }
        try {
            return Files.readAllBytes(localPath);
        } catch (IOException ex) {
            throw new BusinessException("Unable to read photo from local storage", HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_READ_ERROR");
        }
    }

    @Override
    public void delete(String storageKey) {
        String safeKey = sanitizeKey(storageKey);
        tryDeleteMinio(safeKey);
        Path localPath = resolveLocalPath(safeKey);
        try {
            Files.deleteIfExists(localPath);
        } catch (IOException ex) {
            log.warn("Failed to delete local fallback photo {}: {}", localPath, ex.getMessage());
        }
    }

    private boolean tryPutMinio(String key, String contentType, byte[] content) {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            return false;
        }
        try {
            URI uri = buildObjectUri(key);
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", contentType != null ? contentType : "application/octet-stream")
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(content))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return true;
            }
            log.debug("MinIO PUT {} returned status {}; falling back to local disk", uri, response.statusCode());
            return false;
        } catch (Exception ex) {
            log.debug("MinIO unavailable for PUT {} ({}); falling back to local disk", key, ex.getMessage());
            return false;
        }
    }

    private byte[] tryGetMinio(String key) {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            return null;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(buildObjectUri(key))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                return response.body();
            }
            return null;
        } catch (Exception ex) {
            log.debug("MinIO unavailable for GET {} ({}); trying local fallback", key, ex.getMessage());
            return null;
        }
    }

    private void tryDeleteMinio(String key) {
        if (properties.getEndpoint() == null || properties.getEndpoint().isBlank()) {
            return;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(buildObjectUri(key))
                    .timeout(Duration.ofSeconds(5))
                    .DELETE()
                    .build();
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception ex) {
            log.debug("MinIO unavailable for DELETE {} ({})", key, ex.getMessage());
        }
    }

    private void writeLocalFallback(String key, byte[] content) {
        Path localPath = resolveLocalPath(key);
        try {
            Files.createDirectories(localPath.getParent());
            Files.write(localPath, content);
        } catch (IOException ex) {
            throw new BusinessException("Failed to store photo on local fallback disk", HttpStatus.INTERNAL_SERVER_ERROR, "STORAGE_WRITE_ERROR");
        }
    }

    private Path resolveLocalPath(String safeKey) {
        Path base = Path.of(properties.getLocalFallbackDir()).toAbsolutePath().normalize();
        Path resolved = base.resolve(safeKey).normalize();
        if (!resolved.startsWith(base)) {
            throw new BusinessException("Invalid storage key", HttpStatus.BAD_REQUEST, "INVALID_STORAGE_KEY");
        }
        return resolved;
    }

    private URI buildObjectUri(String key) {
        String base = properties.getEndpoint().replaceAll("/+$", "");
        return URI.create(base + "/" + properties.getBucket() + "/" + key);
    }

    private static String sanitizeFilename(String filename) {
        if (filename == null || filename.isBlank()) {
            return "photo.jpg";
        }
        String base = Path.of(filename).getFileName().toString();
        return base.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private static String sanitizeKey(String key) {
        if (key == null || key.isBlank() || key.contains("..")) {
            throw new BusinessException("Invalid storage key", HttpStatus.BAD_REQUEST, "INVALID_STORAGE_KEY");
        }
        return key.replaceAll("^/+", "");
    }
}
