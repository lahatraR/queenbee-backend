package com.queenbee.api.admin.entity;

import com.queenbee.api.alerte.entity.Gravite;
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
 * JPA entity mapped to {@code queenbee.incident}.
 */
@Entity
@Table(name = "incident")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_incident", nullable = false, updatable = false)
    private UUID idIncident;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_incident", nullable = false, columnDefinition = "e_type_incident")
    private TypeIncident typeIncident;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "gravite_incident", nullable = false, columnDefinition = "e_gravite")
    private Gravite graviteIncident;

    @Column(name = "composant_concerne", length = 120)
    private String composantConcerne;

    @Column(name = "description_incident", nullable = false, columnDefinition = "text")
    private String descriptionIncident;

    @Column(name = "ouvert_le", nullable = false)
    private Instant ouvertLe;

    @Column(name = "cloture_le")
    private Instant clotureLe;

    @Column(name = "action_corrective", columnDefinition = "text")
    private String actionCorrective;

    @Column(name = "id_environnement", nullable = false)
    private UUID idEnvironnement;

    @Column(name = "id_traite_par")
    private UUID idTraitePar;

    @PrePersist
    void onCreate() {
        if (ouvertLe == null) {
            ouvertLe = Instant.now();
        }
    }

    public UUID getIdIncident() {
        return idIncident;
    }

    public void setIdIncident(UUID idIncident) {
        this.idIncident = idIncident;
    }

    public TypeIncident getTypeIncident() {
        return typeIncident;
    }

    public void setTypeIncident(TypeIncident typeIncident) {
        this.typeIncident = typeIncident;
    }

    public Gravite getGraviteIncident() {
        return graviteIncident;
    }

    public void setGraviteIncident(Gravite graviteIncident) {
        this.graviteIncident = graviteIncident;
    }

    public String getComposantConcerne() {
        return composantConcerne;
    }

    public void setComposantConcerne(String composantConcerne) {
        this.composantConcerne = composantConcerne;
    }

    public String getDescriptionIncident() {
        return descriptionIncident;
    }

    public void setDescriptionIncident(String descriptionIncident) {
        this.descriptionIncident = descriptionIncident;
    }

    public Instant getOuvertLe() {
        return ouvertLe;
    }

    public void setOuvertLe(Instant ouvertLe) {
        this.ouvertLe = ouvertLe;
    }

    public Instant getClotureLe() {
        return clotureLe;
    }

    public void setClotureLe(Instant clotureLe) {
        this.clotureLe = clotureLe;
    }

    public String getActionCorrective() {
        return actionCorrective;
    }

    public void setActionCorrective(String actionCorrective) {
        this.actionCorrective = actionCorrective;
    }

    public UUID getIdEnvironnement() {
        return idEnvironnement;
    }

    public void setIdEnvironnement(UUID idEnvironnement) {
        this.idEnvironnement = idEnvironnement;
    }

    public UUID getIdTraitePar() {
        return idTraitePar;
    }

    public void setIdTraitePar(UUID idTraitePar) {
        this.idTraitePar = idTraitePar;
    }
}
