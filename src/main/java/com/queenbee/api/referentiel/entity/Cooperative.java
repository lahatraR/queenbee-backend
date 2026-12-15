package com.queenbee.api.referentiel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "cooperative", schema = "queenbee")
public class Cooperative {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_cooperative", nullable = false, updatable = false)
    private UUID idCooperative;

    @Column(name = "nom_cooperative", nullable = false, length = 150)
    private String nomCooperative;

    @Column(name = "localite", length = 120)
    private String localite;

    @Column(name = "telephone_cooperative", length = 30)
    private String telephoneCooperative;

    @Column(name = "email_cooperative", length = 254)
    private String emailCooperative;

    @Column(name = "date_adhesion", nullable = false)
    private LocalDate dateAdhesion;

    @Column(name = "actif_cooperative", nullable = false)
    private boolean actifCooperative = true;

    protected Cooperative() {
    }

    public Cooperative(UUID idCooperative, String nomCooperative, String localite, String telephoneCooperative,
                       String emailCooperative, LocalDate dateAdhesion, boolean actifCooperative) {
        this.idCooperative = idCooperative;
        this.nomCooperative = nomCooperative;
        this.localite = localite;
        this.telephoneCooperative = telephoneCooperative;
        this.emailCooperative = emailCooperative;
        this.dateAdhesion = dateAdhesion;
        this.actifCooperative = actifCooperative;
    }

    public UUID getIdCooperative() {
        return idCooperative;
    }

    public String getNomCooperative() {
        return nomCooperative;
    }

    public void setNomCooperative(String nomCooperative) {
        this.nomCooperative = nomCooperative;
    }

    public String getLocalite() {
        return localite;
    }

    public void setLocalite(String localite) {
        this.localite = localite;
    }

    public String getTelephoneCooperative() {
        return telephoneCooperative;
    }

    public void setTelephoneCooperative(String telephoneCooperative) {
        this.telephoneCooperative = telephoneCooperative;
    }

    public String getEmailCooperative() {
        return emailCooperative;
    }

    public void setEmailCooperative(String emailCooperative) {
        this.emailCooperative = emailCooperative;
    }

    public LocalDate getDateAdhesion() {
        return dateAdhesion;
    }

    public void setDateAdhesion(LocalDate dateAdhesion) {
        this.dateAdhesion = dateAdhesion;
    }

    public boolean isActifCooperative() {
        return actifCooperative;
    }

    public void setActifCooperative(boolean actifCooperative) {
        this.actifCooperative = actifCooperative;
    }
}
