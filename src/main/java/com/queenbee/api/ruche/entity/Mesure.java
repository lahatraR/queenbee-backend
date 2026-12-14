package com.queenbee.api.ruche.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.locationtech.jts.geom.Point;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "mesure",
        schema = "queenbee",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_mesure_trame",
                columnNames = {"id_ruche", "horodatage_mesure", "compteur_trame"}
        )
)
public class Mesure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mesure", nullable = false, updatable = false)
    private Long idMesure;

    @Column(name = "horodatage_mesure", nullable = false)
    private Instant horodatageMesure;

    @Column(name = "compteur_trame", nullable = false)
    private int compteurTrame;

    @Column(name = "position_mesure", columnDefinition = "queenbee.geo_point")
    private Point positionMesure;

    @Column(name = "poids_kg", precision = 6, scale = 2)
    private BigDecimal poidsKg;

    @Column(name = "temp_interne_c", precision = 5, scale = 2)
    private BigDecimal tempInterneC;

    @Column(name = "temp_externe_c", precision = 5, scale = 2)
    private BigDecimal tempExterneC;

    @Column(name = "humidite_pct", precision = 5, scale = 2)
    private BigDecimal humiditePct;

    @Column(name = "score_acoustique", precision = 4, scale = 3)
    private BigDecimal scoreAcoustique;

    @Column(name = "batterie_pct")
    private Integer batteriePct;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    protected Mesure() {
    }

    public Mesure(Instant horodatageMesure, int compteurTrame, Point positionMesure,
                  BigDecimal poidsKg, BigDecimal tempInterneC, BigDecimal tempExterneC,
                  BigDecimal humiditePct, BigDecimal scoreAcoustique, Integer batteriePct,
                  UUID idRuche) {
        this.horodatageMesure = horodatageMesure;
        this.compteurTrame = compteurTrame;
        this.positionMesure = positionMesure;
        this.poidsKg = poidsKg;
        this.tempInterneC = tempInterneC;
        this.tempExterneC = tempExterneC;
        this.humiditePct = humiditePct;
        this.scoreAcoustique = scoreAcoustique;
        this.batteriePct = batteriePct;
        this.idRuche = idRuche;
    }

    public Long getIdMesure() {
        return idMesure;
    }

    public Instant getHorodatageMesure() {
        return horodatageMesure;
    }

    public void setHorodatageMesure(Instant horodatageMesure) {
        this.horodatageMesure = horodatageMesure;
    }

    public int getCompteurTrame() {
        return compteurTrame;
    }

    public void setCompteurTrame(int compteurTrame) {
        this.compteurTrame = compteurTrame;
    }

    public Point getPositionMesure() {
        return positionMesure;
    }

    public void setPositionMesure(Point positionMesure) {
        this.positionMesure = positionMesure;
    }

    public BigDecimal getPoidsKg() {
        return poidsKg;
    }

    public void setPoidsKg(BigDecimal poidsKg) {
        this.poidsKg = poidsKg;
    }

    public BigDecimal getTempInterneC() {
        return tempInterneC;
    }

    public void setTempInterneC(BigDecimal tempInterneC) {
        this.tempInterneC = tempInterneC;
    }

    public BigDecimal getTempExterneC() {
        return tempExterneC;
    }

    public void setTempExterneC(BigDecimal tempExterneC) {
        this.tempExterneC = tempExterneC;
    }

    public BigDecimal getHumiditePct() {
        return humiditePct;
    }

    public void setHumiditePct(BigDecimal humiditePct) {
        this.humiditePct = humiditePct;
    }

    public BigDecimal getScoreAcoustique() {
        return scoreAcoustique;
    }

    public void setScoreAcoustique(BigDecimal scoreAcoustique) {
        this.scoreAcoustique = scoreAcoustique;
    }

    public Integer getBatteriePct() {
        return batteriePct;
    }

    public void setBatteriePct(Integer batteriePct) {
        this.batteriePct = batteriePct;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
