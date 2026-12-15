package com.queenbee.api.common;

/**
 * User roles matching PostgreSQL enum {@code queenbee.e_role}.
 */
public enum Role {
    APICULTEUR,
    COORDINATEUR,
    GESTIONNAIRE,
    ADMINISTRATEUR;

    /** Privileged roles must enter a TOTP code after their password (CDC 8.2). */
    public boolean requiresMfa() {
        return this != APICULTEUR;
    }

    public String asAuthority() {
        return "ROLE_" + name();
    }
}
