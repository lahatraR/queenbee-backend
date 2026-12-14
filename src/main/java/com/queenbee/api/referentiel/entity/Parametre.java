package com.queenbee.api.referentiel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "parametre", schema = "queenbee")
public class Parametre {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_parametre", nullable = false, updatable = false)
    private UUID idParametre;

    @Column(name = "code_parametre", nullable = false, unique = true, length = 40)
    private String codeParametre;

    @Column(name = "libelle_parametre", nullable = false, length = 120)
    private String libelleParametre;

    @Column(name = "unite", nullable = false, length = 10)
    private String unite;

    @Column(name = "valeur_defaut", precision = 10, scale = 3)
    private BigDecimal valeurDefaut;

    protected Parametre() {
    }

    public Parametre(UUID idParametre, String codeParametre, String libelleParametre,
                     String unite, BigDecimal valeurDefaut) {
        this.idParametre = idParametre;
        this.codeParametre = codeParametre;
        this.libelleParametre = libelleParametre;
        this.unite = unite;
        this.valeurDefaut = valeurDefaut;
    }

    public UUID getIdParametre() {
        return idParametre;
    }

    public String getCodeParametre() {
        return codeParametre;
    }

    public void setCodeParametre(String codeParametre) {
        this.codeParametre = codeParametre;
    }

    public String getLibelleParametre() {
        return libelleParametre;
    }

    public void setLibelleParametre(String libelleParametre) {
        this.libelleParametre = libelleParametre;
    }

    public String getUnite() {
        return unite;
    }

    public void setUnite(String unite) {
        this.unite = unite;
    }

    public BigDecimal getValeurDefaut() {
        return valeurDefaut;
    }

    public void setValeurDefaut(BigDecimal valeurDefaut) {
        this.valeurDefaut = valeurDefaut;
    }
}
