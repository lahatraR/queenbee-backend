package com.queenbee.api.auth.entity;

import com.queenbee.api.common.Role;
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

import java.time.Instant;
import java.util.UUID;

/**
 * User account entity mapped to {@code queenbee.utilisateur}.
 */
@Entity
@Table(name = "utilisateur", schema = "queenbee")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_utilisateur", nullable = false, updatable = false)
    private UUID idUtilisateur;

    @Column(name = "email", nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "telephone", length = 30)
    private String telephone;

    @Column(name = "mot_de_passe_hash", nullable = false, columnDefinition = "text")
    private String motDePasseHash;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    @Column(name = "langue", nullable = false, length = 5)
    private String langue = "fr";

    @Column(name = "mfa_secret_chiffre", columnDefinition = "text")
    private String mfaSecretChiffre;

    @Column(name = "mfa_activee_le")
    private Instant mfaActiveeLe;

    @Column(name = "tentatives_echouees", nullable = false)
    private int tentativesEchouees = 0;

    @Column(name = "bloque_jusqu_a")
    private Instant bloqueJusquA;

    @Column(name = "consentement_le")
    private Instant consentementLe;

    @Column(name = "compte_cree_le", nullable = false, updatable = false)
    private Instant compteCreeLe = Instant.now();

    @Column(name = "desactive_le")
    private Instant desactiveLe;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "role", nullable = false, columnDefinition = "e_role")
    private Role role;

    public UUID getIdUtilisateur() {
        return idUtilisateur;
    }

    public void setIdUtilisateur(UUID idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTelephone() {
        return telephone;
    }

    public void setTelephone(String telephone) {
        this.telephone = telephone;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getLangue() {
        return langue;
    }

    public void setLangue(String langue) {
        this.langue = langue;
    }

    public String getMfaSecretChiffre() {
        return mfaSecretChiffre;
    }

    public void setMfaSecretChiffre(String mfaSecretChiffre) {
        this.mfaSecretChiffre = mfaSecretChiffre;
    }

    public Instant getMfaActiveeLe() {
        return mfaActiveeLe;
    }

    public void setMfaActiveeLe(Instant mfaActiveeLe) {
        this.mfaActiveeLe = mfaActiveeLe;
    }

    public int getTentativesEchouees() {
        return tentativesEchouees;
    }

    public void setTentativesEchouees(int tentativesEchouees) {
        this.tentativesEchouees = tentativesEchouees;
    }

    public Instant getBloqueJusquA() {
        return bloqueJusquA;
    }

    public void setBloqueJusquA(Instant bloqueJusquA) {
        this.bloqueJusquA = bloqueJusquA;
    }

    public Instant getConsentementLe() {
        return consentementLe;
    }

    public void setConsentementLe(Instant consentementLe) {
        this.consentementLe = consentementLe;
    }

    public Instant getCompteCreeLe() {
        return compteCreeLe;
    }

    public void setCompteCreeLe(Instant compteCreeLe) {
        this.compteCreeLe = compteCreeLe;
    }

    public Instant getDesactiveLe() {
        return desactiveLe;
    }

    public void setDesactiveLe(Instant desactiveLe) {
        this.desactiveLe = desactiveLe;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }
}
