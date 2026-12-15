package com.queenbee.api.referentiel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "pays", schema = "queenbee")
public class Pays {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_pays", nullable = false, updatable = false)
    private UUID idPays;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "code_iso", nullable = false, unique = true, length = 2)
    private String codeIso;

    @Column(name = "nom_pays", nullable = false, length = 100)
    private String nomPays;

    @Column(name = "fuseau_horaire", nullable = false, length = 64)
    private String fuseauHoraire;

    protected Pays() {
    }

    public Pays(UUID idPays, String codeIso, String nomPays, String fuseauHoraire) {
        this.idPays = idPays;
        this.codeIso = codeIso;
        this.nomPays = nomPays;
        this.fuseauHoraire = fuseauHoraire;
    }

    public UUID getIdPays() {
        return idPays;
    }

    public String getCodeIso() {
        return codeIso;
    }

    public void setCodeIso(String codeIso) {
        this.codeIso = codeIso;
    }

    public String getNomPays() {
        return nomPays;
    }

    public void setNomPays(String nomPays) {
        this.nomPays = nomPays;
    }

    public String getFuseauHoraire() {
        return fuseauHoraire;
    }

    public void setFuseauHoraire(String fuseauHoraire) {
        this.fuseauHoraire = fuseauHoraire;
    }
}
