package com.queenbee.api.terrain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.queenbee.api.terrain.service.MinioOrLocalPhotoStorageService;
import com.queenbee.api.terrain.service.PhotoStorageService;
import com.queenbee.api.terrain.service.StorageProperties;

class MinioOrLocalPhotoStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void storeLoadDelete_fallsBackToLocalDiskWhenEndpointBlank() {
        StorageProperties properties = new StorageProperties();
        properties.setEndpoint("");
        properties.setLocalFallbackDir(tempDir.toString());

        MinioOrLocalPhotoStorageService service = new MinioOrLocalPhotoStorageService(properties);
        UUID visitId = UUID.randomUUID();
        byte[] payload = "queenbee-photo-bytes".getBytes(StandardCharsets.UTF_8);

        PhotoStorageService.StoredPhoto stored = service.store(visitId, "hive.jpg", "image/jpeg", payload);

        assertTrue(stored.storageKey().startsWith("visites/" + visitId + "/"));
        assertArrayEquals(payload, service.load(stored.storageKey()));

        service.delete(stored.storageKey());
    }
}
