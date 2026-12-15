package com.queenbee.api.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.version_image}.
 */
@Entity
@Table(name = "version_image")
public class VersionImage {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_version", nullable = false, updatable = false)
    private UUID idVersion;

    @Column(name = "tag_image", nullable = false, length = 128)
    private String tagImage;

    @Column(name = "digest_image", nullable = false, length = 71, unique = true)
    private String digestImage;

    @Column(name = "commit_sha", nullable = false, length = 40)
    private String commitSha;

    @Column(name = "url_execution_ci", columnDefinition = "text")
    private String urlExecutionCi;

    @Column(name = "construite_le", nullable = false)
    private Instant construiteLe;

    @Column(name = "id_service", nullable = false)
    private UUID idService;

    @PrePersist
    void onCreate() {
        if (construiteLe == null) {
            construiteLe = Instant.now();
        }
    }

    public UUID getIdVersion() {
        return idVersion;
    }

    public void setIdVersion(UUID idVersion) {
        this.idVersion = idVersion;
    }

    public String getTagImage() {
        return tagImage;
    }

    public void setTagImage(String tagImage) {
        this.tagImage = tagImage;
    }

    public String getDigestImage() {
        return digestImage;
    }

    public void setDigestImage(String digestImage) {
        this.digestImage = digestImage;
    }

    public String getCommitSha() {
        return commitSha;
    }

    public void setCommitSha(String commitSha) {
        this.commitSha = commitSha;
    }

    public String getUrlExecutionCi() {
        return urlExecutionCi;
    }

    public void setUrlExecutionCi(String urlExecutionCi) {
        this.urlExecutionCi = urlExecutionCi;
    }

    public Instant getConstruiteLe() {
        return construiteLe;
    }

    public void setConstruiteLe(Instant construiteLe) {
        this.construiteLe = construiteLe;
    }

    public UUID getIdService() {
        return idService;
    }

    public void setIdService(UUID idService) {
        this.idService = idService;
    }
}
