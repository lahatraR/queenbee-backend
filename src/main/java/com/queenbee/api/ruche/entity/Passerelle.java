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

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "passerelle", schema = "queenbee")
public class Passerelle {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_passerelle", nullable = false, updatable = false)
    private UUID idPasserelle;

    @Column(name = "gateway_eui", nullable = false, unique = true, length = 16)
    private String gatewayEui;

    @Column(name = "nom_passerelle", nullable = false, length = 60)
    private String nomPasserelle;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "statut_passerelle", nullable = false)
    private StatutEquipement statutPasserelle = StatutEquipement.EN_SERVICE;

    @Column(name = "dernier_heartbeat")
    private Instant dernierHeartbeat;

    @Column(name = "id_site", nullable = false)
    private UUID idSite;

    protected Passerelle() {
    }

    public Passerelle(UUID idPasserelle, String gatewayEui, String nomPasserelle,
                      StatutEquipement statutPasserelle, Instant dernierHeartbeat, UUID idSite) {
        this.idPasserelle = idPasserelle;
        this.gatewayEui = gatewayEui;
        this.nomPasserelle = nomPasserelle;
        this.statutPasserelle = statutPasserelle;
        this.dernierHeartbeat = dernierHeartbeat;
        this.idSite = idSite;
    }

    public UUID getIdPasserelle() {
        return idPasserelle;
    }

    public String getGatewayEui() {
        return gatewayEui;
    }

    public void setGatewayEui(String gatewayEui) {
        this.gatewayEui = gatewayEui;
    }

    public String getNomPasserelle() {
        return nomPasserelle;
    }

    public void setNomPasserelle(String nomPasserelle) {
        this.nomPasserelle = nomPasserelle;
    }

    public StatutEquipement getStatutPasserelle() {
        return statutPasserelle;
    }

    public void setStatutPasserelle(StatutEquipement statutPasserelle) {
        this.statutPasserelle = statutPasserelle;
    }

    public Instant getDernierHeartbeat() {
        return dernierHeartbeat;
    }

    public void setDernierHeartbeat(Instant dernierHeartbeat) {
        this.dernierHeartbeat = dernierHeartbeat;
    }

    public UUID getIdSite() {
        return idSite;
    }

    public void setIdSite(UUID idSite) {
        this.idSite = idSite;
    }
}
