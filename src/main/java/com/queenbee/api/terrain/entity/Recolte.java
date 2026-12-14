package com.queenbee.api.terrain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Honey harvest declaration entity mapped to {@code queenbee.recolte}.
 */
@Entity
@Table(name = "recolte", schema = "queenbee")
public class Recolte {

    @Id
    @Column(name = "id_recolte", nullable = false, updatable = false)
    private UUID idRecolte;

    @Column(name = "date_recolte", nullable = false)
    private LocalDate dateRecolte;

    @Column(name = "quantite_kg", nullable = false, precision = 7, scale = 2)
    private BigDecimal quantiteKg;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "decision_recolte", columnDefinition = "e_decision_recolte")
    private DecisionRecolte decisionRecolte;

    @Column(name = "date_decision")
    private Instant dateDecision;

    @Column(name = "commentaire_decision", columnDefinition = "text")
    private String commentaireDecision;

    @Version
    @Column(name = "version_recolte", nullable = false)
    private Integer versionRecolte = 1;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    @PrePersist
    void prePersist() {
        if (idRecolte == null) {
            idRecolte = UUID.randomUUID();
        }
        if (versionRecolte == null) {
            versionRecolte = 1;
        }
    }

    public UUID getIdRecolte() {
        return idRecolte;
    }

    public void setIdRecolte(UUID idRecolte) {
        this.idRecolte = idRecolte;
    }

    public LocalDate getDateRecolte() {
        return dateRecolte;
    }

    public void setDateRecolte(LocalDate dateRecolte) {
        this.dateRecolte = dateRecolte;
    }

    public BigDecimal getQuantiteKg() {
        return quantiteKg;
    }

    public void setQuantiteKg(BigDecimal quantiteKg) {
        this.quantiteKg = quantiteKg;
    }

    public DecisionRecolte getDecisionRecolte() {
        return decisionRecolte;
    }

    public void setDecisionRecolte(DecisionRecolte decisionRecolte) {
        this.decisionRecolte = decisionRecolte;
    }

    public Instant getDateDecision() {
        return dateDecision;
    }

    public void setDateDecision(Instant dateDecision) {
        this.dateDecision = dateDecision;
    }

    public String getCommentaireDecision() {
        return commentaireDecision;
    }

    public void setCommentaireDecision(String commentaireDecision) {
        this.commentaireDecision = commentaireDecision;
    }

    public Integer getVersionRecolte() {
        return versionRecolte;
    }

    public void setVersionRecolte(Integer versionRecolte) {
        this.versionRecolte = versionRecolte;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
