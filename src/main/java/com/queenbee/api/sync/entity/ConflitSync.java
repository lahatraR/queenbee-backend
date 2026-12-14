package com.queenbee.api.sync.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/**
 * Sync conflict record mapped to {@code queenbee.conflit_sync}.
 */
@Entity
@Table(name = "conflit_sync", schema = "queenbee")
public class ConflitSync {

    @Id
    @Column(name = "id_conflit", nullable = false, updatable = false)
    private UUID idConflit;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_objet_conflit", nullable = false, length = 30)
    private TypeObjetConflit typeObjetConflit;

    @Column(name = "id_objet_conflit", nullable = false)
    private UUID idObjetConflit;

    @Column(name = "version_client", nullable = false)
    private Integer versionClient;

    @Column(name = "version_serveur", nullable = false)
    private Integer versionServeur;

    @Column(name = "detecte_le", nullable = false)
    private Instant detecteLe;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "resolution", columnDefinition = "e_resolution")
    private ResolutionSync resolution;

    @Column(name = "resolu_le")
    private Instant resoluLe;

    @Column(name = "id_synchronisation", nullable = false)
    private UUID idSynchronisation;

    @PrePersist
    void prePersist() {
        if (idConflit == null) {
            idConflit = UUID.randomUUID();
        }
        if (detecteLe == null) {
            detecteLe = Instant.now();
        }
    }

    public UUID getIdConflit() {
        return idConflit;
    }

    public void setIdConflit(UUID idConflit) {
        this.idConflit = idConflit;
    }

    public TypeObjetConflit getTypeObjetConflit() {
        return typeObjetConflit;
    }

    public void setTypeObjetConflit(TypeObjetConflit typeObjetConflit) {
        this.typeObjetConflit = typeObjetConflit;
    }

    public UUID getIdObjetConflit() {
        return idObjetConflit;
    }

    public void setIdObjetConflit(UUID idObjetConflit) {
        this.idObjetConflit = idObjetConflit;
    }

    public Integer getVersionClient() {
        return versionClient;
    }

    public void setVersionClient(Integer versionClient) {
        this.versionClient = versionClient;
    }

    public Integer getVersionServeur() {
        return versionServeur;
    }

    public void setVersionServeur(Integer versionServeur) {
        this.versionServeur = versionServeur;
    }

    public Instant getDetecteLe() {
        return detecteLe;
    }

    public void setDetecteLe(Instant detecteLe) {
        this.detecteLe = detecteLe;
    }

    public ResolutionSync getResolution() {
        return resolution;
    }

    public void setResolution(ResolutionSync resolution) {
        this.resolution = resolution;
    }

    public Instant getResoluLe() {
        return resoluLe;
    }

    public void setResoluLe(Instant resoluLe) {
        this.resoluLe = resoluLe;
    }

    public UUID getIdSynchronisation() {
        return idSynchronisation;
    }

    public void setIdSynchronisation(UUID idSynchronisation) {
        this.idSynchronisation = idSynchronisation;
    }
}
