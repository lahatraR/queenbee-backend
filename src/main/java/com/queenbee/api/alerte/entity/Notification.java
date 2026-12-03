package com.queenbee.api.alerte.entity;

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
 * JPA entity mapped to {@code queenbee.notification}.
 */
@Entity
@Table(name = "notification")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_notification", nullable = false, updatable = false)
    private UUID idNotification;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "canal", nullable = false, columnDefinition = "e_canal")
    private CanalNotification canal = CanalNotification.PUSH;

    @Column(name = "titre_notification", nullable = false, length = 150)
    private String titreNotification;

    @Column(name = "message_notification", nullable = false, columnDefinition = "text")
    private String messageNotification;

    @Column(name = "lien_profond", columnDefinition = "text")
    private String lienProfond;

    @Column(name = "emise_le", nullable = false)
    private Instant emiseLe;

    @Column(name = "envoyee_le")
    private Instant envoyeeLe;

    @Column(name = "erreur_envoi", columnDefinition = "text")
    private String erreurEnvoi;

    @Column(name = "lue_le")
    private Instant lueLe;

    @Column(name = "id_alerte")
    private UUID idAlerte;

    @Column(name = "id_destinataire", nullable = false)
    private UUID idDestinataire;

    @PrePersist
    void onCreate() {
        if (emiseLe == null) {
            emiseLe = Instant.now();
        }
        if (canal == null) {
            canal = CanalNotification.PUSH;
        }
    }

    public UUID getIdNotification() {
        return idNotification;
    }

    public void setIdNotification(UUID idNotification) {
        this.idNotification = idNotification;
    }

    public CanalNotification getCanal() {
        return canal;
    }

    public void setCanal(CanalNotification canal) {
        this.canal = canal;
    }

    public String getTitreNotification() {
        return titreNotification;
    }

    public void setTitreNotification(String titreNotification) {
        this.titreNotification = titreNotification;
    }

    public String getMessageNotification() {
        return messageNotification;
    }

    public void setMessageNotification(String messageNotification) {
        this.messageNotification = messageNotification;
    }

    public String getLienProfond() {
        return lienProfond;
    }

    public void setLienProfond(String lienProfond) {
        this.lienProfond = lienProfond;
    }

    public Instant getEmiseLe() {
        return emiseLe;
    }

    public void setEmiseLe(Instant emiseLe) {
        this.emiseLe = emiseLe;
    }

    public Instant getEnvoyeeLe() {
        return envoyeeLe;
    }

    public void setEnvoyeeLe(Instant envoyeeLe) {
        this.envoyeeLe = envoyeeLe;
    }

    public String getErreurEnvoi() {
        return erreurEnvoi;
    }

    public void setErreurEnvoi(String erreurEnvoi) {
        this.erreurEnvoi = erreurEnvoi;
    }

    public Instant getLueLe() {
        return lueLe;
    }

    public void setLueLe(Instant lueLe) {
        this.lueLe = lueLe;
    }

    public UUID getIdAlerte() {
        return idAlerte;
    }

    public void setIdAlerte(UUID idAlerte) {
        this.idAlerte = idAlerte;
    }

    public UUID getIdDestinataire() {
        return idDestinataire;
    }

    public void setIdDestinataire(UUID idDestinataire) {
        this.idDestinataire = idDestinataire;
    }
}
