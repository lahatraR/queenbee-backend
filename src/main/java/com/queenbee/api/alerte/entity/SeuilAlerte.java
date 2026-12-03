package com.queenbee.api.alerte.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.seuil_alerte}.
 */
@Entity
@Table(name = "seuil_alerte")
public class SeuilAlerte {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_seuil", nullable = false, updatable = false)
    private UUID idSeuil;

    @Column(name = "valeur_seuil", nullable = false, precision = 10, scale = 3)
    private BigDecimal valeurSeuil;

    @Column(name = "actif_seuil", nullable = false)
    private boolean actifSeuil = true;

    @Column(name = "id_type_ruche", nullable = false)
    private UUID idTypeRuche;

    @Column(name = "id_site", nullable = false)
    private UUID idSite;

    @Column(name = "id_parametre", nullable = false)
    private UUID idParametre;

    public UUID getIdSeuil() {
        return idSeuil;
    }

    public void setIdSeuil(UUID idSeuil) {
        this.idSeuil = idSeuil;
    }

    public BigDecimal getValeurSeuil() {
        return valeurSeuil;
    }

    public void setValeurSeuil(BigDecimal valeurSeuil) {
        this.valeurSeuil = valeurSeuil;
    }

    public boolean isActifSeuil() {
        return actifSeuil;
    }

    public void setActifSeuil(boolean actifSeuil) {
        this.actifSeuil = actifSeuil;
    }

    public UUID getIdTypeRuche() {
        return idTypeRuche;
    }

    public void setIdTypeRuche(UUID idTypeRuche) {
        this.idTypeRuche = idTypeRuche;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }

    public UUID getIdParametre() {
        return idParametre;
    }

    public void setIdParametre(UUID idParametre) {
        this.idParametre = idParametre;
    }
}
