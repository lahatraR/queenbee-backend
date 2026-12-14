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

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Field visit or inspection entity mapped to {@code queenbee.visite}.
 */
@Entity
@Table(name = "visite", schema = "queenbee")
public class Visite {

    @Id
    @Column(name = "id_visite", nullable = false, updatable = false)
    private UUID idVisite;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "origine_visite", nullable = false, columnDefinition = "e_origine_visite")
    private OrigineVisite origineVisite;

    @Column(name = "date_prevue")
    private LocalDate datePrevue;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "priorite_visite", nullable = false, columnDefinition = "e_priorite")
    private Priorite prioriteVisite = Priorite.NORMALE;

    @Column(name = "motif_visite", columnDefinition = "text")
    private String motifVisite;

    @Column(name = "date_realisation")
    private Instant dateRealisation;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "etat_general", columnDefinition = "e_etat_colonie")
    private EtatColonie etatGeneral;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "reine_presente", columnDefinition = "e_presence_reine")
    private PresenceReine reinePresente;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "comportement", columnDefinition = "e_comportement")
    private Comportement comportement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "reserves_miel", columnDefinition = "e_niveau_reserve")
    private NiveauReserve reservesMiel;

    @Column(name = "observations", columnDefinition = "text")
    private String observations;

    @Column(name = "anomalie_signalee", nullable = false)
    private boolean anomalieSignalee = false;

    @Column(name = "visite_annulee_le")
    private Instant visiteAnnuleeLe;

    @Version
    @Column(name = "version_visite", nullable = false)
    private Integer versionVisite = 1;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    @PrePersist
    void prePersist() {
        if (idVisite == null) {
            idVisite = UUID.randomUUID();
        }
        if (prioriteVisite == null) {
            prioriteVisite = Priorite.NORMALE;
        }
        if (versionVisite == null) {
            versionVisite = 1;
        }
    }

    public UUID getIdVisite() {
        return idVisite;
    }

    public void setIdVisite(UUID idVisite) {
        this.idVisite = idVisite;
    }

    public OrigineVisite getOrigineVisite() {
        return origineVisite;
    }

    public void setOrigineVisite(OrigineVisite origineVisite) {
        this.origineVisite = origineVisite;
    }

    public LocalDate getDatePrevue() {
        return datePrevue;
    }

    public void setDatePrevue(LocalDate datePrevue) {
        this.datePrevue = datePrevue;
    }

    public Priorite getPrioriteVisite() {
        return prioriteVisite;
    }

    public void setPrioriteVisite(Priorite prioriteVisite) {
        this.prioriteVisite = prioriteVisite;
    }

    public String getMotifVisite() {
        return motifVisite;
    }

    public void setMotifVisite(String motifVisite) {
        this.motifVisite = motifVisite;
    }

    public Instant getDateRealisation() {
        return dateRealisation;
    }

    public void setDateRealisation(Instant dateRealisation) {
        this.dateRealisation = dateRealisation;
    }

    public EtatColonie getEtatGeneral() {
        return etatGeneral;
    }

    public void setEtatGeneral(EtatColonie etatGeneral) {
        this.etatGeneral = etatGeneral;
    }

    public PresenceReine getReinePresente() {
        return reinePresente;
    }

    public void setReinePresente(PresenceReine reinePresente) {
        this.reinePresente = reinePresente;
    }

    public Comportement getComportement() {
        return comportement;
    }

    public void setComportement(Comportement comportement) {
        this.comportement = comportement;
    }

    public NiveauReserve getReservesMiel() {
        return reservesMiel;
    }

    public void setReservesMiel(NiveauReserve reservesMiel) {
        this.reservesMiel = reservesMiel;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    public boolean isAnomalieSignalee() {
        return anomalieSignalee;
    }

    public void setAnomalieSignalee(boolean anomalieSignalee) {
        this.anomalieSignalee = anomalieSignalee;
    }

    public Instant getVisiteAnnuleeLe() {
        return visiteAnnuleeLe;
    }

    public void setVisiteAnnuleeLe(Instant visiteAnnuleeLe) {
        this.visiteAnnuleeLe = visiteAnnuleeLe;
    }

    public Integer getVersionVisite() {
        return versionVisite;
    }

    public void setVersionVisite(Integer versionVisite) {
        this.versionVisite = versionVisite;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
