package com.queenbee.api.terrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Inspection photo metadata entity mapped to {@code queenbee.photo_visite}.
 */
@Entity
@Table(name = "photo_visite", schema = "queenbee")
public class PhotoVisite {

    @Id
    @Column(name = "id_photo", nullable = false, updatable = false)
    private UUID idPhoto;

    @Column(name = "cle_stockage", nullable = false, columnDefinition = "text")
    private String cleStockage;

    @Column(name = "taille_octets", nullable = false)
    private Integer tailleOctets;

    @Column(name = "prise_le")
    private Instant priseLe;

    @Column(name = "televersee_le")
    private Instant televerseeLe;

    @Column(name = "id_visite", nullable = false)
    private UUID idVisite;

    @PrePersist
    void prePersist() {
        if (idPhoto == null) {
            idPhoto = UUID.randomUUID();
        }
    }

    public UUID getIdPhoto() {
        return idPhoto;
    }

    public void setIdPhoto(UUID idPhoto) {
        this.idPhoto = idPhoto;
    }

    public String getCleStockage() {
        return cleStockage;
    }

    public void setCleStockage(String cleStockage) {
        this.cleStockage = cleStockage;
    }

    public Integer getTailleOctets() {
        return tailleOctets;
    }

    public void setTailleOctets(Integer tailleOctets) {
        this.tailleOctets = tailleOctets;
    }

    public Instant getPriseLe() {
        return priseLe;
    }

    public void setPriseLe(Instant priseLe) {
        this.priseLe = priseLe;
    }

    public Instant getTeleverseeLe() {
        return televerseeLe;
    }

    public void setTeleverseeLe(Instant televerseeLe) {
        this.televerseeLe = televerseeLe;
    }

    public UUID getIdVisite() {
        return idVisite;
    }

    public void setIdVisite(UUID idVisite) {
        this.idVisite = idVisite;
    }
}
