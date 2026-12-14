package com.queenbee.api.terrain.entity;

/**
 * Colony state observed during an inspection matching PostgreSQL enum {@code queenbee.e_etat_colonie}.
 */
public enum EtatColonie {
    BON,
    MOYEN,
    FAIBLE,
    CRITIQUE
}
