package com.queenbee.api.referentiel.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "type_ruche", schema = "queenbee")
public class TypeRuche {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_type_ruche", nullable = false, updatable = false)
    private UUID idTypeRuche;

    @Column(name = "libelle_type_ruche", nullable = false, unique = true, length = 60)
    private String libelleTypeRuche;

    protected TypeRuche() {
    }

    public TypeRuche(UUID idTypeRuche, String libelleTypeRuche) {
        this.idTypeRuche = idTypeRuche;
        this.libelleTypeRuche = libelleTypeRuche;
    }

    public UUID getIdTypeRuche() {
        return idTypeRuche;
    }

    public String getLibelleTypeRuche() {
        return libelleTypeRuche;
    }

    public void setLibelleTypeRuche(String libelleTypeRuche) {
        this.libelleTypeRuche = libelleTypeRuche;
    }
}
