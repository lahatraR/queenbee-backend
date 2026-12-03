package com.queenbee.api.common;

import org.springframework.security.access.AccessDeniedException;

import java.util.Set;
import java.util.UUID;

/**
 * Authorization perimeter contract enforcing row-level access per user role:
 * <ul>
 *   <li>{@link Role#APICULTEUR}: only hives assigned to them (and their sites)</li>
 *   <li>{@link Role#COORDINATEUR}: only sites they coordinate (and hives on those sites)</li>
 *   <li>{@link Role#GESTIONNAIRE} / {@link Role#ADMINISTRATEUR}: global access</li>
 * </ul>
 */
public interface PerimetreService {

    default boolean hasGlobalAccess(Role role) {
        return role == Role.GESTIONNAIRE || role == Role.ADMINISTRATEUR;
    }

    boolean canAccessSite(UUID userId, Role role, UUID siteId);

    boolean canAccessHive(UUID userId, Role role, UUID hiveId);

    Set<UUID> getAccessibleSiteIds(UUID userId, Role role);

    default void assertCanAccessSite(UUID userId, Role role, UUID siteId) {
        if (!canAccessSite(userId, role, siteId)) {
            throw new AccessDeniedException("Access denied to site " + siteId);
        }
    }

    default void assertCanAccessHive(UUID userId, Role role, UUID hiveId) {
        if (!canAccessHive(userId, role, hiveId)) {
            throw new AccessDeniedException("Access denied to hive " + hiveId);
        }
    }
}
