package com.queenbee.api.alerte.entity;

/**
 * Alert types matching PostgreSQL enum {@code queenbee.e_type_alerte}.
 */
public enum TypeAlerte {
    ESSAIMAGE,
    AFFAIBLISSEMENT,
    STRESS_THERMIQUE,
    COLONIE_MORTE,
    CHUTE_POIDS,
    DEPLACEMENT_NON_DECLARE,
    CAPTEUR_SILENCIEUX,
    CANICULE,
    INTEGRITE_DONNEES
}
