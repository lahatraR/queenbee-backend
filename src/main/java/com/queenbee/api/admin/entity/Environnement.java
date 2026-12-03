package com.queenbee.api.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.environnement}.
 */
@Entity
@Table(name = "environnement")
public class Environnement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_environnement", nullable = false, updatable = false)
    private UUID idEnvironnement;

    @Column(name = "nom_environnement", nullable = false, length = 60, unique = true)
    private String nomEnvironnement;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_environnement", nullable = false, columnDefinition = "e_type_environnement")
    private TypeEnvironnement typeEnvironnement;

    @Column(name = "url_supervision", columnDefinition = "text")
    private String urlSupervision;

    @Column(name = "id_site", unique = true)
    private UUID idSite;

    public UUID getIdEnvironnement() {
        return idEnvironnement;
    }

    public void setIdEnvironnement(UUID idEnvironnement) {
        this.idEnvironnement = idEnvironnement;
    }

    public String getNomEnvironnement() {
        return nomEnvironnement;
    }

    public void setNomEnvironnement(String nomEnvironnement) {
        this.nomEnvironnement = nomEnvironnement;
    }

    public TypeEnvironnement getTypeEnvironnement() {
        return typeEnvironnement;
    }

    public void setTypeEnvironnement(TypeEnvironnement typeEnvironnement) {
        this.typeEnvironnement = typeEnvironnement;
    }

    public String getUrlSupervision() {
        return urlSupervision;
    }

    public void setUrlSupervision(String urlSupervision) {
        this.urlSupervision = urlSupervision;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }
}
