package com.queenbee.api.terrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.locationtech.jts.geom.Point;

import java.time.Instant;
import java.util.UUID;

/**
 * Hive transhumance / movement entity mapped to {@code queenbee.deplacement}.
 */
@Entity
@Table(name = "deplacement", schema = "queenbee")
public class Deplacement {

    @Id
    @Column(name = "id_deplacement", nullable = false, updatable = false)
    private UUID idDeplacement;

    @Column(name = "date_debut_deplacement", nullable = false)
    private Instant dateDebutDeplacement;

    @Column(name = "date_fin_deplacement")
    private Instant dateFinDeplacement;

    @Column(name = "position_destination", nullable = false, columnDefinition = "queenbee.geo_point")
    private Point positionDestination;

    @Column(name = "deplacement_annule_le")
    private Instant deplacementAnnuleLe;

    @Version
    @Column(name = "version_deplacement", nullable = false)
    private Integer versionDeplacement = 1;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    @PrePersist
    void prePersist() {
        if (idDeplacement == null) {
            idDeplacement = UUID.randomUUID();
        }
        if (versionDeplacement == null) {
            versionDeplacement = 1;
        }
    }

    public UUID getIdDeplacement() {
        return idDeplacement;
    }

    public void setIdDeplacement(UUID idDeplacement) {
        this.idDeplacement = idDeplacement;
    }

    public Instant getDateDebutDeplacement() {
        return dateDebutDeplacement;
    }

    public void setDateDebutDeplacement(Instant dateDebutDeplacement) {
        this.dateDebutDeplacement = dateDebutDeplacement;
    }

    public Instant getDateFinDeplacement() {
        return dateFinDeplacement;
    }

    public void setDateFinDeplacement(Instant dateFinDeplacement) {
        this.dateFinDeplacement = dateFinDeplacement;
    }

    public Point getPositionDestination() {
        return positionDestination;
    }

    public void setPositionDestination(Point positionDestination) {
        this.positionDestination = positionDestination;
    }

    public Instant getDeplacementAnnuleLe() {
        return deplacementAnnuleLe;
    }

    public void setDeplacementAnnuleLe(Instant deplacementAnnuleLe) {
        this.deplacementAnnuleLe = deplacementAnnuleLe;
    }

    public Integer getVersionDeplacement() {
        return versionDeplacement;
    }

    public void setVersionDeplacement(Integer versionDeplacement) {
        this.versionDeplacement = versionDeplacement;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
