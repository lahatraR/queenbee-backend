package com.queenbee.api.terrain.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Storage configuration bound to {@code queenbee.storage.*} in {@code application.yml}.
 */
@Component
@ConfigurationProperties(prefix = "queenbee.storage")
public class StorageProperties {

    private String endpoint = "http://localhost:9000";
    private String accessKey = "queenbee";
    private String secretKey = "change-me";
    private String bucket = "queenbee-photos";
    private String localFallbackDir = System.getProperty("java.io.tmpdir") + "/queenbee-photos";

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public String getBucket() {
        return bucket;
    }

    public void setBucket(String bucket) {
        this.bucket = bucket;
    }

    public String getLocalFallbackDir() {
        return localFallbackDir;
    }

    public void setLocalFallbackDir(String localFallbackDir) {
        this.localFallbackDir = localFallbackDir;
    }
}
