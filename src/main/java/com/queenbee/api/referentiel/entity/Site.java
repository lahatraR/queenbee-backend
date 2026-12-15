package com.queenbee.api.referentiel.entity;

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

import java.util.UUID;

@Entity
@Table(name = "site", schema = "queenbee")
public class Site {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_site", nullable = false, updatable = false)
    private UUID idSite;

    @Column(name = "code_site", nullable = false, unique = true, length = 20)
    private String codeSite;

    @Column(name = "nom_site", nullable = false, length = 120)
    private String nomSite;

    @Column(name = "region", columnDefinition = "text")
    private String region;

    @Column(name = "localisation_site", nullable = false, columnDefinition = "queenbee.geo_point")
    private Point localisationSite;

    @Column(name = "altitude_m")
    private Integer altitudeM;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "profil_climatique", nullable = false)
    private ProfilClimatique profilClimatique;

    @Column(name = "actif_site", nullable = false)
    private boolean actifSite = true;

    @Column(name = "id_pays", nullable = false)
    private UUID idPays;

    protected Site() {
    }

    public Site(UUID idSite, String codeSite, String nomSite, String region, Point localisationSite,
                Integer altitudeM, ProfilClimatique profilClimatique, boolean actifSite, UUID idPays) {
        this.idSite = idSite;
        this.codeSite = codeSite;
        this.nomSite = nomSite;
        this.region = region;
        this.localisationSite = localisationSite;
        this.altitudeM = altitudeM;
        this.profilClimatique = profilClimatique;
        this.actifSite = actifSite;
        this.idPays = idPays;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public String getCodeSite() {
        return codeSite;
    }

    public void setCodeSite(String codeSite) {
        this.codeSite = codeSite;
    }

    public String getNomSite() {
        return nomSite;
    }

    public void setNomSite(String nomSite) {
        this.nomSite = nomSite;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public Point getLocalisationSite() {
        return localisationSite;
    }

    public void setLocalisationSite(Point localisationSite) {
        this.localisationSite = localisationSite;
    }

    public Integer getAltitudeM() {
        return altitudeM;
    }

    public void setAltitudeM(Integer altitudeM) {
        this.altitudeM = altitudeM;
    }

    public ProfilClimatique getProfilClimatique() {
        return profilClimatique;
    }

    public void setProfilClimatique(ProfilClimatique profilClimatique) {
        this.profilClimatique = profilClimatique;
    }

    public boolean isActifSite() {
        return actifSite;
    }

    public void setActifSite(boolean actifSite) {
        this.actifSite = actifSite;
    }

    public UUID getIdPays() {
        return idPays;
    }

    public void setIdPays(UUID idPays) {
        this.idPays = idPays;
    }
}
