package com.queenbee.api.security;

import com.queenbee.api.common.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PerimetreServiceImplTest {

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query query;

    private PerimetreServiceImpl perimetreService;

    @BeforeEach
    void setUp() {
        perimetreService = new PerimetreServiceImpl(entityManager);
    }

    @Test
    void globalRoles_canAccessAnySiteAndHiveWithoutQuerying() {
        UUID userId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        assertTrue(perimetreService.canAccessSite(userId, Role.GESTIONNAIRE, siteId));
        assertTrue(perimetreService.canAccessHive(userId, Role.ADMINISTRATEUR, hiveId));
        verifyNoInteractions(entityManager);
    }

    @Test
    void nullInputs_returnFalseAndEmptySet() {
        assertFalse(perimetreService.canAccessSite(null, Role.APICULTEUR, UUID.randomUUID()));
        assertFalse(perimetreService.canAccessHive(UUID.randomUUID(), null, UUID.randomUUID()));
        assertTrue(perimetreService.getAccessibleSiteIds(null, Role.APICULTEUR).isEmpty());
    }

    @Test
    void coordinateur_canAccessSite_queriesDatabase() {
        UUID userId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter("userId", userId)).thenReturn(query);
        when(query.setParameter("siteId", siteId)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(Boolean.TRUE);

        assertTrue(perimetreService.canAccessSite(userId, Role.COORDINATEUR, siteId));
    }

    @Test
    void apiculteur_canAccessHive_returnsFalseWhenNotAssigned() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter("userId", userId)).thenReturn(query);
        when(query.setParameter("hiveId", hiveId)).thenReturn(query);
        when(query.getSingleResult()).thenReturn(Boolean.FALSE);

        assertFalse(perimetreService.canAccessHive(userId, Role.APICULTEUR, hiveId));
    }

    @Test
    void getAccessibleSiteIds_returnsDistinctSitesForApiculteur() {
        UUID userId = UUID.randomUUID();
        UUID site1 = UUID.randomUUID();
        UUID site2 = UUID.randomUUID();
        when(entityManager.createNativeQuery(anyString())).thenReturn(query);
        when(query.setParameter("userId", userId)).thenReturn(query);
        when(query.getResultList()).thenReturn(List.of(site1, site2));

        Set<UUID> result = perimetreService.getAccessibleSiteIds(userId, Role.APICULTEUR);
        assertEquals(Set.of(site1, site2), result);
    }
}
