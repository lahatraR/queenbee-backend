package com.queenbee.api.admin.entity;

/**
 * Incident types matching PostgreSQL enum {@code queenbee.e_type_incident}.
 */
public enum TypeIncident {
    DEPLOIEMENT_ECHOUE,
    PASSERELLE_HORS_LIGNE,
    CAPTEUR_HORS_LIGNE,
    FILE_SATUREE,
    SYNCHRO_BLOQUEE,
    SERVICE_INDISPONIBLE,
    BROUILLAGE,
    AUTRE
}
