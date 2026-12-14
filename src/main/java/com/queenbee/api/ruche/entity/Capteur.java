package com.queenbee.api.ruche.entity;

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

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "capteur", schema = "queenbee")
public class Capteur {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_capteur", nullable = false, updatable = false)
    private UUID idCapteur;

    @Column(name = "dev_eui", nullable = false, unique = true, length = 16)
    private String devEui;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "type_capteur", nullable = false)
    private TypeCapteur typeCapteur;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "statut_capteur", nullable = false)
    private StatutEquipement statutCapteur = StatutEquipement.EN_SERVICE;

    @Column(name = "date_installation_capteur")
    private LocalDate dateInstallationCapteur;

    @Column(name = "id_ruche", nullable = false)
    private UUID idRuche;

    protected Capteur() {
    }

    public Capteur(UUID idCapteur, String devEui, TypeCapteur typeCapteur,
                   StatutEquipement statutCapteur, LocalDate dateInstallationCapteur, UUID idRuche) {
        this.idCapteur = idCapteur;
        this.devEui = devEui;
        this.typeCapteur = typeCapteur;
        this.statutCapteur = statutCapteur;
        this.dateInstallationCapteur = dateInstallationCapteur;
        this.idRuche = idRuche;
    }

    public UUID getIdCapteur() {
        return idCapteur;
    }

    public String getDevEui() {
        return devEui;
    }

    public void setDevEui(String devEui) {
        this.devEui = devEui;
    }

    public TypeCapteur getTypeCapteur() {
        return typeCapteur;
    }

    public void setTypeCapteur(TypeCapteur typeCapteur) {
        this.typeCapteur = typeCapteur;
    }

    public StatutEquipement getStatutCapteur() {
        return statutCapteur;
    }

    public void setStatutCapteur(StatutEquipement statutCapteur) {
        this.statutCapteur = statutCapteur;
    }

    public LocalDate getDateInstallationCapteur() {
        return dateInstallationCapteur;
    }

    public void setDateInstallationCapteur(LocalDate dateInstallationCapteur) {
        this.dateInstallationCapteur = dateInstallationCapteur;
    }

    public UUID getIdRuche() {
        return idRuche;
    }

    public void setIdRuche(UUID idRuche) {
        this.idRuche = idRuche;
    }
}
