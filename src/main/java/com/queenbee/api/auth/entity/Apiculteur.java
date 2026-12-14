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

import java.time.LocalDate;
import java.util.UUID;

/**
 * Beekeeper subtype entity mapped to {@code queenbee.apiculteur}.
 */
@Entity
@Table(name = "apiculteur", schema = "queenbee")
public class Apiculteur {

    @Id
    @Column(name = "id_utilisateur", nullable = false, updatable = false)
    private UUID idUtilisateur;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false, columnDefinition = "e_role")
    private Role role = Role.APICULTEUR;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "genre", columnDefinition = "e_genre")
    private Genre genre;

    @Column(name = "date_entree_cooperative", nullable = false)
    private LocalDate dateEntreeCooperative = LocalDate.now();

    @Column(name = "id_cooperative", nullable = false)
    private UUID idCooperative;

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

    public Genre getGenre() {
        return genre;
    }

    public void setGenre(Genre genre) {
        this.genre = genre;
    }

    public LocalDate getDateEntreeCooperative() {
        return dateEntreeCooperative;
    }

    public void setDateEntreeCooperative(LocalDate dateEntreeCooperative) {
        this.dateEntreeCooperative = dateEntreeCooperative;
    }

    public UUID getIdCooperative() {
        return idCooperative;
    }

    public void setIdCooperative(UUID idCooperative) {
        this.idCooperative = idCooperative;
    }
}
