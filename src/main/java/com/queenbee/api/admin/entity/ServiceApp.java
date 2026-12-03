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
 * JPA entity mapped to {@code queenbee.service}.
 */
@Entity
@Table(name = "service")
public class ServiceApp {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_service", nullable = false, updatable = false)
    private UUID idService;

    @Column(name = "nom_service", nullable = false, length = 60, unique = true)
    private String nomService;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_service", nullable = false, columnDefinition = "e_type_service")
    private TypeService typeService;

    @Column(name = "depot_git", columnDefinition = "text")
    private String depotGit;

    public UUID getIdService() {
        return idService;
    }

    public void setIdService(UUID idService) {
        this.idService = idService;
    }

    public String getNomService() {
        return nomService;
    }

    public void setNomService(String nomService) {
        this.nomService = nomService;
    }

    public TypeService getTypeService() {
        return typeService;
    }

    public void setTypeService(TypeService typeService) {
        this.typeService = typeService;
    }

    public String getDepotGit() {
        return depotGit;
    }

    public void setDepotGit(String depotGit) {
        this.depotGit = depotGit;
    }
}
