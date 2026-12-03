package com.queenbee.api.admin.entity;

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

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.deploiement}.
 */
@Entity
@Table(name = "deploiement")
public class Deploiement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_deploiement", nullable = false, updatable = false)
    private UUID idDeploiement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "declencheur_deploiement", nullable = false, columnDefinition = "e_declencheur")
    private DeclencheurDeploiement declencheurDeploiement = DeclencheurDeploiement.AUTOMATIQUE;

    @Column(name = "debut_deploiement", nullable = false)
    private Instant debutDeploiement;

    @Column(name = "fin_deploiement")
    private Instant finDeploiement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "resultat_deploiement", columnDefinition = "e_resultat_deploiement")
    private ResultatDeploiement resultatDeploiement;

    @Column(name = "motif_echec", columnDefinition = "text")
    private String motifEchec;

    @Column(name = "id_version", nullable = false)
    private UUID idVersion;

    @Column(name = "id_environnement", nullable = false)
    private UUID idEnvironnement;

    @PrePersist
    void onCreate() {
        if (debutDeploiement == null) {
            debutDeploiement = Instant.now();
        }
        if (declencheurDeploiement == null) {
            declencheurDeploiement = DeclencheurDeploiement.AUTOMATIQUE;
        }
    }

    public UUID getIdDeploiement() {
        return idDeploiement;
    }

    public void setIdDeploiement(UUID idDeploiement) {
        this.idDeploiement = idDeploiement;
    }

    public DeclencheurDeploiement getDeclencheurDeploiement() {
        return declencheurDeploiement;
    }

    public void setDeclencheurDeploiement(DeclencheurDeploiement declencheurDeploiement) {
        this.declencheurDeploiement = declencheurDeploiement;
    }

    public Instant getDebutDeploiement() {
        return debutDeploiement;
    }

    public void setDebutDeploiement(Instant debutDeploiement) {
        this.debutDeploiement = debutDeploiement;
    }

    public Instant getFinDeploiement() {
        return finDeploiement;
    }

    public void setFinDeploiement(Instant finDeploiement) {
        this.finDeploiement = finDeploiement;
    }

    public ResultatDeploiement getResultatDeploiement() {
        return resultatDeploiement;
    }

    public void setResultatDeploiement(ResultatDeploiement resultatDeploiement) {
        this.resultatDeploiement = resultatDeploiement;
    }

    public String getMotifEchec() {
        return motifEchec;
    }

    public void setMotifEchec(String motifEchec) {
        this.motifEchec = motifEchec;
    }

    public UUID getIdVersion() {
        return idVersion;
    }

    public void setIdVersion(UUID idVersion) {
        this.idVersion = idVersion;
    }

    public UUID getIdEnvironnement() {
        return idEnvironnement;
    }

    public void setIdEnvironnement(UUID idEnvironnement) {
        this.idEnvironnement = idEnvironnement;
    }
}
