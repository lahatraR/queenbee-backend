package com.queenbee.api.alerte.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.alerte}.
 */
@Entity
@Table(name = "alerte")
public class Alerte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_alerte", nullable = false, updatable = false)
    private UUID idAlerte;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_alerte", nullable = false, columnDefinition = "e_type_alerte")
    private TypeAlerte typeAlerte;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "source_alerte", nullable = false, columnDefinition = "e_source_alerte")
    private SourceAlerte sourceAlerte;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "gravite_alerte", nullable = false, columnDefinition = "e_gravite")
    private Gravite graviteAlerte;

    @Column(name = "niveau_confiance", precision = 4, scale = 3)
    private BigDecimal niveauConfiance;

    @Column(name = "message_alerte", nullable = false, columnDefinition = "text")
    private String messageAlerte;

    @Column(name = "recommandation", columnDefinition = "text")
    private String recommandation;

    @Column(name = "declenchee_le", nullable = false)
    private Instant declencheeLe;

    @Column(name = "prise_en_charge_le")
    private Instant priseEnChargeLe;

    @Column(name = "cloturee_le")
    private Instant clotureeLe;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "issue_alerte", columnDefinition = "e_issue_alerte")
    private IssueAlerte issueAlerte;

    @Column(name = "commentaire_cloture", columnDefinition = "text")
    private String commentaireCloture;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    @Column(name = "id_pris_en_charge_par")
    private UUID idPrisEnChargePar;

    @PrePersist
    void onCreate() {
        if (declencheeLe == null) {
            declencheeLe = Instant.now();
        }
    }

    public UUID getIdAlerte() {
        return idAlerte;
    }

    public void setIdAlerte(UUID idAlerte) {
        this.idAlerte = idAlerte;
    }

    public TypeAlerte getTypeAlerte() {
        return typeAlerte;
    }

    public void setTypeAlerte(TypeAlerte typeAlerte) {
        this.typeAlerte = typeAlerte;
    }

    public SourceAlerte getSourceAlerte() {
        return sourceAlerte;
    }

    public void setSourceAlerte(SourceAlerte sourceAlerte) {
        this.sourceAlerte = sourceAlerte;
    }

    public Gravite getGraviteAlerte() {
        return graviteAlerte;
    }

    public void setGraviteAlerte(Gravite graviteAlerte) {
        this.graviteAlerte = graviteAlerte;
    }

    public BigDecimal getNiveauConfiance() {
        return niveauConfiance;
    }

    public void setNiveauConfiance(BigDecimal niveauConfiance) {
        this.niveauConfiance = niveauConfiance;
    }

    public String getMessageAlerte() {
        return messageAlerte;
    }

    public void setMessageAlerte(String messageAlerte) {
        this.messageAlerte = messageAlerte;
    }

    public String getRecommandation() {
        return recommandation;
    }

    public void setRecommandation(String recommandation) {
        this.recommandation = recommandation;
    }

    public Instant getDeclencheeLe() {
        return declencheeLe;
    }

    public void setDeclencheeLe(Instant declencheeLe) {
        this.declencheeLe = declencheeLe;
    }

    public Instant getPriseEnChargeLe() {
        return priseEnChargeLe;
    }

    public void setPriseEnChargeLe(Instant priseEnChargeLe) {
        this.priseEnChargeLe = priseEnChargeLe;
    }

    public Instant getClotureeLe() {
        return clotureeLe;
    }

    public void setClotureeLe(Instant clotureeLe) {
        this.clotureeLe = clotureeLe;
    }

    public IssueAlerte getIssueAlerte() {
        return issueAlerte;
    }

    public void setIssueAlerte(IssueAlerte issueAlerte) {
        this.issueAlerte = issueAlerte;
    }

    public String getCommentaireCloture() {
        return commentaireCloture;
    }

    public void setCommentaireCloture(String commentaireCloture) {
        this.commentaireCloture = commentaireCloture;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }

    public UUID getIdPrisEnChargePar() {
        return idPrisEnChargePar;
    }

    public void setIdPrisEnChargePar(UUID idPrisEnChargePar) {
        this.idPrisEnChargePar = idPrisEnChargePar;
    }
}
