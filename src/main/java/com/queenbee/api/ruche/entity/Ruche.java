package com.queenbee.api.ruche.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.locationtech.jts.geom.Point;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "ruche", schema = "queenbee")
public class Ruche {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_ruche", nullable = false, updatable = false)
    private UUID idRuche;

    @Column(name = "code_ruche", nullable = false, unique = true, length = 30)
    private String codeRuche;

    @Column(name = "position_reference", nullable = false, columnDefinition = "queenbee.geo_point")
    private Point positionReference;

    @Column(name = "rayon_tolerance", nullable = false)
    private int rayonTolerance = 50;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "statut_ruche", nullable = false)
    private StatutRuche statutRuche = StatutRuche.ACTIVE;

    @Column(name = "date_installation_ruche")
    private LocalDate dateInstallationRuche;

    @Column(name = "id_site", nullable = false)
    private UUID idSite;

    @Column(name = "id_type_ruche", nullable = false)
    private UUID idTypeRuche;

    @Column(name = "id_apiculteur", nullable = false)
    private UUID idApiculteur;

    protected Ruche() {
    }

    public Ruche(UUID idRuche, String codeRuche, Point positionReference, int rayonTolerance,
                 StatutRuche statutRuche, LocalDate dateInstallationRuche,
                 UUID idSite, UUID idTypeRuche, UUID idApiculteur) {
        this.idRuche = idRuche;
        this.codeRuche = codeRuche;
        this.positionReference = positionReference;
        this.rayonTolerance = rayonTolerance;
        this.statutRuche = statutRuche;
        this.dateInstallationRuche = dateInstallationRuche;
        this.idSite = idSite;
        this.idTypeRuche = idTypeRuche;
        this.idApiculteur = idApiculteur;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public String getCodeRuche() {
        return codeRuche;
    }

    public void setCodeRuche(String codeRuche) {
        this.codeRuche = codeRuche;
    }

    public Point getPositionReference() {
        return positionReference;
    }

    public void setPositionReference(Point positionReference) {
        this.positionReference = positionReference;
    }

    public int getRayonTolerance() {
        return rayonTolerance;
    }

    public void setRayonTolerance(int rayonTolerance) {
        this.rayonTolerance = rayonTolerance;
    }

    public StatutRuche getStatutRuche() {
        return statutRuche;
    }

    public void setStatutRuche(StatutRuche statutRuche) {
        this.statutRuche = statutRuche;
    }

    public LocalDate getDateInstallationRuche() {
        return dateInstallationRuche;
    }

    public void setDateInstallationRuche(LocalDate dateInstallationRuche) {
        this.dateInstallationRuche = dateInstallationRuche;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }

    public UUID getIdTypeRuche() {
        return idTypeRuche;
    }

    public void setIdTypeRuche(UUID idTypeRuche) {
        this.idTypeRuche = idTypeRuche;
    }

    public UUID getIdApiculteur() {
        return idApiculteur;
    }

    public void setIdApiculteur(UUID idApiculteur) {
        this.idApiculteur = idApiculteur;
    }
}
