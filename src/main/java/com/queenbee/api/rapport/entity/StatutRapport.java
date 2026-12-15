package com.queenbee.api.rapport.entity;

/**
 * Life cycle of an impact report, stored as text in {@code rapport_impact.statut}.
 */
public enum StatutRapport {
    /** Generated and downloadable as PDF. */
    GENERE,
    /** Sent by email to its recipients. */
    ENVOYE
}
