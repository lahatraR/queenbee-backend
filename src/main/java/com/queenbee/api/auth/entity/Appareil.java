package com.queenbee.api.auth.entity;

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
 * Registered user device and refresh session entity mapped to {@code queenbee.appareil}.
 */
@Entity
@Table(name = "appareil", schema = "queenbee")
public class Appareil {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_appareil", nullable = false, updatable = false)
    private UUID idAppareil;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "plateforme", nullable = false, columnDefinition = "e_plateforme")
    private Plateforme plateforme;

    @Column(name = "version_app", length = 20)
    private String versionApp;

    @Column(name = "jeton_push", columnDefinition = "text")
    private String jetonPush;

    @Column(name = "enregistre_le", nullable = false, updatable = false)
    private Instant enregistreLe = Instant.now();

    @Column(name = "refresh_token_hash", columnDefinition = "text")
    private String refreshTokenHash;

    @Column(name = "session_ouverte_le")
    private Instant sessionOuverteLe;

    @Column(name = "session_expire_le")
    private Instant sessionExpireLe;

    @Column(name = "session_revoquee_le")
    private Instant sessionRevoqueeLe;

    @Column(name = "id_utilisateur", nullable = false)
    private UUID idUtilisateur;

    public UUID getIdAppareil() {
        return idAppareil;
    }

    public void setIdAppareil(UUID idAppareil) {
        this.idAppareil = idAppareil;
    }

    public Plateforme getPlateforme() {
        return plateforme;
    }

    public void setPlateforme(Plateforme plateforme) {
        this.plateforme = plateforme;
    }

    public String getVersionApp() {
        return versionApp;
    }

    public void setVersionApp(String versionApp) {
        this.versionApp = versionApp;
    }

    public String getJetonPush() {
        return jetonPush;
    }

    public void setJetonPush(String jetonPush) {
        this.jetonPush = jetonPush;
    }

    public Instant getEnregistreLe() {
        return enregistreLe;
    }

    public void setEnregistreLe(Instant enregistreLe) {
        this.enregistreLe = enregistreLe;
    }

    public String getRefreshTokenHash() {
        return refreshTokenHash;
    }

    public void setRefreshTokenHash(String refreshTokenHash) {
        this.refreshTokenHash = refreshTokenHash;
    }

    public Instant getSessionOuverteLe() {
        return sessionOuverteLe;
    }

    public void setSessionOuverteLe(Instant sessionOuverteLe) {
        this.sessionOuverteLe = sessionOuverteLe;
    }

    public Instant getSessionExpireLe() {
        return sessionExpireLe;
    }

    public void setSessionExpireLe(Instant sessionExpireLe) {
        this.sessionExpireLe = sessionExpireLe;
    }

    public Instant getSessionRevoqueeLe() {
        return sessionRevoqueeLe;
    }

    public void setSessionRevoqueeLe(Instant sessionRevoqueeLe) {
        this.sessionRevoqueeLe = sessionRevoqueeLe;
    }

    public UUID getIdUtilisateur() {
        return idUtilisateur;
    }

    public void setIdUtilisateur(UUID idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }
}
