package com.queenbee.api.common;

/**
 * User roles matching PostgreSQL enum {@code queenbee.e_role}.
 */
public enum Role {
    APICULTEUR,
    COORDINATEUR,
    GESTIONNAIRE,
    ADMINISTRATEUR;

    public String asAuthority() {
        return "ROLE_" + name();
    }
}
