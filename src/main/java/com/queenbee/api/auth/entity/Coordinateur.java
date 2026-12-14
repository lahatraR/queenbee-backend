package com.queenbee.api.auth.entity;

import com.queenbee.api.common.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

/**
 * Site coordinator subtype entity mapped to {@code queenbee.coordinateur}.
 */
@Entity
@Table(name = "coordinateur", schema = "queenbee")
public class Coordinateur {

    @Id
    @Column(name = "id_utilisateur", nullable = false, updatable = false)
    private UUID idUtilisateur;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false, columnDefinition = "e_role")
    private Role role = Role.COORDINATEUR;

    @Column(name = "id_site", nullable = false, unique = true)
    private UUID idSite;

    public UUID getIdUtilisateur() {
        return idUtilisateur;
    }

    public void setIdUtilisateur(UUID idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }
}
