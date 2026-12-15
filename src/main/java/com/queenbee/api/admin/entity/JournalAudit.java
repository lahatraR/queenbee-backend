package com.queenbee.api.admin.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.net.InetAddress;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * JPA entity mapped to {@code queenbee.journal_audit}.
 */
@Entity
@Table(name = "journal_audit")
public class JournalAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_journal", nullable = false, updatable = false)
    private Long idJournal;

    @Column(name = "action", nullable = false, length = 60)
    private String action;

    @Column(name = "type_objet_audit", length = 60)
    private String typeObjetAudit;

    @Column(name = "id_objet_audit", length = 64)
    private String idObjetAudit;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "details_audit", columnDefinition = "jsonb")
    private Map<String, Object> detailsAudit;

    @JdbcTypeCode(SqlTypes.INET)
    @Column(name = "adresse_ip", columnDefinition = "inet")
    private InetAddress adresseIp;

    @Column(name = "horodatage_audit", nullable = false)
    private Instant horodatageAudit;

    @Column(name = "id_utilisateur")
    private UUID idUtilisateur;

    @PrePersist
    void onCreate() {
        if (horodatageAudit == null) {
            horodatageAudit = Instant.now();
        }
    }

    public Long getIdJournal() {
        return idJournal;
    }

    public void setIdJournal(Long idJournal) {
        this.idJournal = idJournal;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getTypeObjetAudit() {
        return typeObjetAudit;
    }

    public void setTypeObjetAudit(String typeObjetAudit) {
        this.typeObjetAudit = typeObjetAudit;
    }

    public String getIdObjetAudit() {
        return idObjetAudit;
    }

    public void setIdObjetAudit(String idObjetAudit) {
        this.idObjetAudit = idObjetAudit;
    }

    public Map<String, Object> getDetailsAudit() {
        return detailsAudit;
    }

    public void setDetailsAudit(Map<String, Object> detailsAudit) {
        this.detailsAudit = detailsAudit;
    }

    public InetAddress getAdresseIp() {
        return adresseIp;
    }

    public void setAdresseIp(InetAddress adresseIp) {
        this.adresseIp = adresseIp;
    }

    public Instant getHorodatageAudit() {
        return horodatageAudit;
    }

    public void setHorodatageAudit(Instant horodatageAudit) {
        this.horodatageAudit = horodatageAudit;
    }

    public UUID getIdUtilisateur() {
        return idUtilisateur;
    }

    public void setIdUtilisateur(UUID idUtilisateur) {
        this.idUtilisateur = idUtilisateur;
    }
}
