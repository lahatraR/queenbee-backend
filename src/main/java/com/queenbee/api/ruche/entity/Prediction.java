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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "prediction", schema = "queenbee")
public class Prediction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_prediction", nullable = false, updatable = false)
    private Long idPrediction;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_prediction", nullable = false)
    private TypePrediction typePrediction;

    @Column(name = "valeur_prediction", nullable = false, precision = 12, scale = 4)
    private BigDecimal valeurPrediction;

    @Column(name = "confiance", nullable = false, precision = 4, scale = 3)
    private BigDecimal confiance;

    @Column(name = "version_modele", nullable = false, columnDefinition = "text")
    private String versionModele;

    @Column(name = "calculee_le", nullable = false)
    private Instant calculeeLe = Instant.now();

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    protected Prediction() {
    }

    public Prediction(TypePrediction typePrediction, BigDecimal valeurPrediction,
                      BigDecimal confiance, String versionModele, Instant calculeeLe, UUID idRuche) {
        this.typePrediction = typePrediction;
        this.valeurPrediction = valeurPrediction;
        this.confiance = confiance;
        this.versionModele = versionModele;
        this.calculeeLe = calculeeLe;
        this.idRuche = idRuche;
    }

    public Long getIdPrediction() {
        return idPrediction;
    }

    public TypePrediction getTypePrediction() {
        return typePrediction;
    }

    public void setTypePrediction(TypePrediction typePrediction) {
        this.typePrediction = typePrediction;
    }

    public BigDecimal getValeurPrediction() {
        return valeurPrediction;
    }

    public void setValeurPrediction(BigDecimal valeurPrediction) {
        this.valeurPrediction = valeurPrediction;
    }

    public BigDecimal getConfiance() {
        return confiance;
    }

    public void setConfiance(BigDecimal confiance) {
        this.confiance = confiance;
    }

    public String getVersionModele() {
        return versionModele;
    }

    public void setVersionModele(String versionModele) {
        this.versionModele = versionModele;
    }

    public Instant getCalculeeLe() {
        return calculeeLe;
    }

    public void setCalculeeLe(Instant calculeeLe) {
        this.calculeeLe = calculeeLe;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
