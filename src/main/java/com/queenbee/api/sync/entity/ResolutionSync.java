package com.queenbee.api.sync.entity;

/**
 * Sync conflict resolution strategy matching PostgreSQL enum {@code queenbee.e_resolution}.
 */
public enum ResolutionSync {
    CLIENT_GAGNE,
    SERVEUR_GAGNE,
    FUSION_MANUELLE
}
