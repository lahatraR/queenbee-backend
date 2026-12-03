package com.queenbee.api.security;

import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * SQL-backed implementation of {@link PerimetreService} enforcing row-level data access per role.
 */
@Service
@Transactional(readOnly = true)
public class PerimetreServiceImpl implements PerimetreService {

    @PersistenceContext
    private EntityManager entityManager;

    public PerimetreServiceImpl() {
    }

    PerimetreServiceImpl(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public boolean canAccessSite(UUID userId, Role role, UUID siteId) {
        if (userId == null || role == null || siteId == null) {
            return false;
        }
        if (hasGlobalAccess(role)) {
            return true;
        }
        String sql = switch (role) {
            case COORDINATEUR -> """
                    SELECT EXISTS(
                        SELECT 1 FROM queenbee.coordinateur
                        WHERE id_utilisateur = :userId AND id_site = :siteId
                    )
                    """;
            case APICULTEUR -> """
                    SELECT EXISTS(
                        SELECT 1 FROM queenbee.ruche
                        WHERE id_site = :siteId AND id_apiculteur = :userId
                    )
                    """;
            case GESTIONNAIRE, ADMINISTRATEUR -> throw new IllegalStateException("Handled by hasGlobalAccess");
        };
        Object result = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .setParameter("siteId", siteId)
                .getSingleResult();
        return Boolean.TRUE.equals(result);
    }

    @Override
    public boolean canAccessHive(UUID userId, Role role, UUID hiveId) {
        if (userId == null || role == null || hiveId == null) {
            return false;
        }
        if (hasGlobalAccess(role)) {
            return true;
        }
        String sql = switch (role) {
            case COORDINATEUR -> """
                    SELECT EXISTS(
                        SELECT 1 FROM queenbee.ruche r
                        JOIN queenbee.coordinateur c ON c.id_site = r.id_site
                        WHERE r.id_ruche = :hiveId AND c.id_utilisateur = :userId
                    )
                    """;
            case APICULTEUR -> """
                    SELECT EXISTS(
                        SELECT 1 FROM queenbee.ruche
                        WHERE id_ruche = :hiveId AND id_apiculteur = :userId
                    )
                    """;
            case GESTIONNAIRE, ADMINISTRATEUR -> throw new IllegalStateException("Handled by hasGlobalAccess");
        };
        Object result = entityManager.createNativeQuery(sql)
                .setParameter("userId", userId)
                .setParameter("hiveId", hiveId)
                .getSingleResult();
        return Boolean.TRUE.equals(result);
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> getAccessibleSiteIds(UUID userId, Role role) {
        if (userId == null || role == null) {
            return Set.of();
        }
        List<UUID> ids;
        if (hasGlobalAccess(role)) {
            ids = entityManager.createNativeQuery("SELECT id_site FROM queenbee.site WHERE actif_site = true")
                    .getResultList();
        } else if (role == Role.COORDINATEUR) {
            ids = entityManager.createNativeQuery(
                            "SELECT id_site FROM queenbee.coordinateur WHERE id_utilisateur = :userId")
                    .setParameter("userId", userId)
                    .getResultList();
        } else {
            ids = entityManager.createNativeQuery(
                            "SELECT DISTINCT id_site FROM queenbee.ruche WHERE id_apiculteur = :userId")
                    .setParameter("userId", userId)
                    .getResultList();
        }
        return new HashSet<>(ids);
    }
}
