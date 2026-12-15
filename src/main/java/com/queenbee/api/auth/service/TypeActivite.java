package com.queenbee.api.auth.service;

import java.util.Map;
import java.util.Set;

/**
 * What a user did, as shown in their activity history. Audit entries store the
 * HTTP method and controller method name (e.g. {@code PUT:updateProfile}); this
 * enum turns them into stable values that clients can rely on.
 */
public enum TypeActivite {
    CONNEXION,
    MODIFICATION_PROFIL,
    AUTRE;

    /** Audit actions written by AuditAspect, keyed by "HTTP method:controller method". */
    private static final Map<String, TypeActivite> BY_ACTION = Map.of(
            "POST:login", CONNEXION,
            "POST:verifyMfa", CONNEXION,
            "PUT:updateProfile", MODIFICATION_PROFIL
    );

    /** Technical entries left out of the history: token refreshes every few minutes, logout. */
    public static final Set<String> HIDDEN_ACTIONS = Set.of("POST:refresh", "POST:logout");

    public static TypeActivite fromAuditAction(String action) {
        return BY_ACTION.getOrDefault(action, AUTRE);
    }
}
