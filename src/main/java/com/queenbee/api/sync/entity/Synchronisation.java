package com.queenbee.api.sync.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Offline synchronization batch entity mapped to {@code queenbee.synchronisation}.
 */
@Entity
@Table(name = "synchronisation", schema = "queenbee")
public class Synchronisation {

    @Id
    @Column(name = "id_synchronisation", nullable = false, updatable = false)
    private UUID idSynchronisation;

    @Column(name = "debut_synchro", nullable = false)
    private Instant debutSynchro;

    @Column(name = "fin_synchro")
    private Instant finSynchro;

    @Column(name = "nb_recus", nullable = false)
    private Integer nbRecus = 0;

    @Column(name = "nb_rejetes", nullable = false)
    private Integer nbRejetes = 0;

    @Column(name = "erreur_synchro", columnDefinition = "text")
    private String erreurSynchro;

    @Column(name = "id_appareil")
    private UUID idAppareil;

    @Column(name = "id_environnement")
    private UUID idEnvironnement;

    @PrePersist
    void prePersist() {
        if (idSynchronisation == null) {
            idSynchronisation = UUID.randomUUID();
        }
        if (debutSynchro == null) {
            debutSynchro = Instant.now();
        }
        if (nbRecus == null) {
            nbRecus = 0;
        }
        if (nbRejetes == null) {
            nbRejetes = 0;
        }
    }

    public UUID getIdSynchronisation() {
        return idSynchronisation;
    }

    public void setIdSynchronisation(UUID idSynchronisation) {
        this.idSynchronisation = idSynchronisation;
    }

    public Instant getDebutSynchro() {
        return debutSynchro;
    }

    public void setDebutSynchro(Instant debutSynchro) {
        this.debutSynchro = debutSynchro;
    }

    public Instant getFinSynchro() {
        return finSynchro;
    }

    public void setFinSynchro(Instant finSynchro) {
        this.finSynchro = finSynchro;
    }

    public Integer getNbRecus() {
        return nbRecus;
    }

    public void setNbRecus(Integer nbRecus) {
        this.nbRecus = nbRecus;
    }

    public Integer getNbRejetes() {
        return nbRejetes;
    }

    public void setNbRejetes(Integer nbRejetes) {
        this.nbRejetes = nbRejetes;
    }

    public String getErreurSynchro() {
        return erreurSynchro;
    }

    public void setErreurSynchro(String erreurSynchro) {
        this.erreurSynchro = erreurSynchro;
    }

    public UUID getIdAppareil() {
        return idAppareil;
    }

    public void setIdAppareil(UUID idAppareil) {
        this.idAppareil = idAppareil;
    }

    public UUID getIdEnvironnement() {
        return idEnvironnement;
    }

    public void setIdEnvironnement(UUID idEnvironnement) {
        this.idEnvironnement = idEnvironnement;
    }
}
