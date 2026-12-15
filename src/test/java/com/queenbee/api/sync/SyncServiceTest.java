package com.queenbee.api.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import com.queenbee.api.sync.dto.SyncDtos.ConflitSyncResponse;
import com.queenbee.api.sync.dto.SyncDtos.ResolveConflitRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPullResponse;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushItem;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushResponse;
import com.queenbee.api.terrain.repository.DeplacementRepository;
import com.queenbee.api.terrain.repository.RecolteRepository;
import com.queenbee.api.terrain.entity.Visite;
import com.queenbee.api.terrain.repository.VisiteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.queenbee.api.sync.entity.ConflitSync;
import com.queenbee.api.sync.entity.ResolutionSync;
import com.queenbee.api.sync.entity.Synchronisation;
import com.queenbee.api.sync.entity.TypeObjetConflit;
import com.queenbee.api.sync.repository.ConflitSyncRepository;
import com.queenbee.api.sync.repository.SynchronisationRepository;
import com.queenbee.api.sync.service.SyncService;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private SynchronisationRepository synchronisationRepository;

    @Mock
    private ConflitSyncRepository conflitSyncRepository;

    @Mock
    private VisiteRepository visiteRepository;

    @Mock
    private RecolteRepository recolteRepository;

    @Mock
    private DeplacementRepository deplacementRepository;

    @Mock
    private PerimetreService perimetreService;

    @InjectMocks
    private SyncService syncService;

    @Test
    void push_duplicateSyncUuid_returnsIdempotentReplay() {
        UUID userId = UUID.randomUUID();
        UUID syncId = UUID.randomUUID();

        Synchronisation existing = new Synchronisation();
        existing.setIdSynchronisation(syncId);
        existing.setDebutSynchro(Instant.now().minusSeconds(10));
        existing.setFinSynchro(Instant.now());
        existing.setNbRecus(2);
        existing.setNbRejetes(0);

        when(synchronisationRepository.findById(syncId)).thenReturn(Optional.of(existing));
        when(conflitSyncRepository.findByIdSynchronisation(syncId)).thenReturn(List.of());

        SyncPushRequest request = new SyncPushRequest(syncId, UUID.randomUUID(), null, List.of());
        SyncPushResponse response = syncService.push(userId, Role.APICULTEUR, request);

        assertTrue(response.idempotentReplay());
        assertEquals(2, response.nbRecus());
        assertEquals(0, response.nbRejetes());
    }

    @Test
    void push_batchExceeding50_throwsBusinessException() {
        UUID userId = UUID.randomUUID();
        UUID syncId = UUID.randomUUID();
        when(synchronisationRepository.findById(syncId)).thenReturn(Optional.empty());

        SyncPushItem item = new SyncPushItem(
                TypeObjetConflit.VISITE,
                UUID.randomUUID(),
                1,
                objectMapper.createObjectNode()
        );
        List<SyncPushItem> items = Collections.nCopies(51, item);

        SyncPushRequest request = new SyncPushRequest(syncId, UUID.randomUUID(), null, items);

        assertThrows(BusinessException.class, () -> syncService.push(userId, Role.APICULTEUR, request));
    }

    @Test
    void push_versionConflict_recordsConflitSync() {
        UUID userId = UUID.randomUUID();
        UUID syncId = UUID.randomUUID();
        UUID visitId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        when(synchronisationRepository.findById(syncId)).thenReturn(Optional.empty());
        when(synchronisationRepository.save(any(Synchronisation.class))).thenAnswer(inv -> inv.getArgument(0));

        Visite serverVisite = new Visite();
        serverVisite.setIdVisite(visitId);
        serverVisite.setIdRuche(hiveId);
        serverVisite.setVersionVisite(4);
        when(visiteRepository.findById(visitId)).thenReturn(Optional.of(serverVisite));
        when(conflitSyncRepository.save(any(ConflitSync.class))).thenAnswer(inv -> {
            ConflitSync c = inv.getArgument(0);
            c.setIdConflit(UUID.randomUUID());
            return c;
        });

        SyncPushItem item = new SyncPushItem(
                TypeObjetConflit.VISITE,
                visitId,
                2,
                objectMapper.createObjectNode().put("observations", "offline note")
        );
        SyncPushRequest request = new SyncPushRequest(syncId, UUID.randomUUID(), null, List.of(item));

        SyncPushResponse response = syncService.push(userId, Role.APICULTEUR, request);

        assertFalse(response.idempotentReplay());
        assertEquals(1, response.nbRecus());
        assertEquals(1, response.nbRejetes());
        assertEquals(1, response.conflits().size());
        assertEquals(2, response.conflits().get(0).versionClient());
        assertEquals(4, response.conflits().get(0).versionServeur());
    }

    @Test
    void pull_scopedUser_queriesAccessibleSites() {
        UUID userId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        Instant cursor = Instant.parse("2026-05-01T00:00:00Z");

        when(perimetreService.hasGlobalAccess(Role.APICULTEUR)).thenReturn(false);
        when(perimetreService.getAccessibleSiteIds(userId, Role.APICULTEUR)).thenReturn(Set.of(siteId));
        when(visiteRepository.findForSyncPullBySiteIds(Set.of(siteId), cursor)).thenReturn(List.of());

        SyncPullResponse response = syncService.pull(userId, Role.APICULTEUR, cursor, List.of(TypeObjetConflit.VISITE));

        assertNotNull(response.nouveauCurseur());
        verify(visiteRepository).findForSyncPullBySiteIds(Set.of(siteId), cursor);
    }

    @Test
    void resolveConflit_alreadyResolved_throwsConflictException() {
        UUID conflitId = UUID.randomUUID();
        ConflitSync conflit = new ConflitSync();
        conflit.setIdConflit(conflitId);
        conflit.setResolution(ResolutionSync.SERVEUR_GAGNE);
        conflit.setResoluLe(Instant.now());

        when(conflitSyncRepository.findById(conflitId)).thenReturn(Optional.of(conflit));

        assertThrows(ConflictException.class,
                () -> syncService.resolveConflit(conflitId, new ResolveConflitRequest(ResolutionSync.CLIENT_GAGNE)));
    }

    @Test
    void resolveConflit_unresolved_updatesResolutionAndTimestamp() {
        UUID conflitId = UUID.randomUUID();
        ConflitSync conflit = new ConflitSync();
        conflit.setIdConflit(conflitId);
        conflit.setTypeObjetConflit(TypeObjetConflit.RECOLTE);
        conflit.setIdObjetConflit(UUID.randomUUID());
        conflit.setVersionClient(1);
        conflit.setVersionServeur(2);
        conflit.setDetecteLe(Instant.now().minusSeconds(30));

        when(conflitSyncRepository.findById(conflitId)).thenReturn(Optional.of(conflit));
        when(conflitSyncRepository.save(any(ConflitSync.class))).thenAnswer(inv -> inv.getArgument(0));

        ConflitSyncResponse response = syncService.resolveConflit(
                conflitId,
                new ResolveConflitRequest(ResolutionSync.CLIENT_GAGNE)
        );

        assertEquals(ResolutionSync.CLIENT_GAGNE, response.resolution());
        assertNotNull(response.resoluLe());
    }
}
