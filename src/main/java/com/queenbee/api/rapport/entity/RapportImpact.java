package com.queenbee.api.rapport.entity;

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
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.rapport_impact} (defined in {@code V3__rapport_impact.sql}).
 */
@Entity
@Table(name = "rapport_impact")
public class RapportImpact {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_rapport", nullable = false, updatable = false)
    private UUID idRapport;

    @Column(name = "titre", nullable = false, length = 200)
    private String titre;

    @Column(name = "type_rapport", nullable = false, length = 50)
    private String typeRapport = "IMPACTS_COOPERATIVE";

    @Column(name = "periode_debut", nullable = false)
    private LocalDate periodeDebut;

    @Column(name = "periode_fin", nullable = false)
    private LocalDate periodeFin;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "donnees_resume", columnDefinition = "jsonb")
    private Map<String, Object> donneesResume;

    @Column(name = "cle_stockage", length = 255)
    private String cleStockage;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 30)
    private StatutRapport statut = StatutRapport.GENERE;

    @Column(name = "genere_le", nullable = false)
    private Instant genereLe;

    @Column(name = "envoye_le")
    private Instant envoyeLe;

    @Column(name = "id_site")
    private UUID idSite;

    @Column(name = "id_cooperative")
    private UUID idCooperative;

    @Column(name = "id_auteur", nullable = false)
    private UUID idAuteur;

    @PrePersist
    void onCreate() {
        if (genereLe == null) {
            genereLe = Instant.now();
        }
        if (typeRapport == null) {
            typeRapport = "IMPACTS_COOPERATIVE";
        }
        if (statut == null) {
            statut = StatutRapport.GENERE;
        }
    }

    public UUID getIdRapport() {
        return idRapport;
    }

    public void setIdRapport(UUID idRapport) {
        this.idRapport = idRapport;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getTypeRapport() {
        return typeRapport;
    }

    public void setTypeRapport(String typeRapport) {
        this.typeRapport = typeRapport;
    }

    public LocalDate getPeriodeDebut() {
        return periodeDebut;
    }

    public void setPeriodeDebut(LocalDate periodeDebut) {
        this.periodeDebut = periodeDebut;
    }

    public LocalDate getPeriodeFin() {
        return periodeFin;
    }

    public void setPeriodeFin(LocalDate periodeFin) {
        this.periodeFin = periodeFin;
    }

    public Map<String, Object> getDonneesResume() {
        return donneesResume;
    }

    public void setDonneesResume(Map<String, Object> donneesResume) {
        this.donneesResume = donneesResume;
    }

    public String getCleStockage() {
        return cleStockage;
    }

    public void setCleStockage(String cleStockage) {
        this.cleStockage = cleStockage;
    }

    public StatutRapport getStatut() {
        return statut;
    }

    public void setStatut(StatutRapport statut) {
        this.statut = statut;
    }

    public Instant getGenereLe() {
        return genereLe;
    }

    public void setGenereLe(Instant genereLe) {
        this.genereLe = genereLe;
    }

    public Instant getEnvoyeLe() {
        return envoyeLe;
    }

    public void setEnvoyeLe(Instant envoyeLe) {
        this.envoyeLe = envoyeLe;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }

    public UUID getIdCooperative() {
        return idCooperative;
    }

    public void setIdCooperative(UUID idCooperative) {
        this.idCooperative = idCooperative;
    }

    public UUID getIdAuteur() {
        return idAuteur;
    }

    public void setIdAuteur(UUID idAuteur) {
        this.idAuteur = idAuteur;
    }
}
