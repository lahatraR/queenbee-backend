package com.queenbee.api.terrain;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateDeplacementRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateVisiteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.DeplacementResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.PatchVisiteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.PhotoVisiteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.RecolteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.ValidateRecolteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.VisiteResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.queenbee.api.terrain.entity.DecisionRecolte;
import com.queenbee.api.terrain.entity.Deplacement;
import com.queenbee.api.terrain.entity.OrigineVisite;
import com.queenbee.api.terrain.entity.PhotoVisite;
import com.queenbee.api.terrain.entity.Priorite;
import com.queenbee.api.terrain.entity.Recolte;
import com.queenbee.api.terrain.entity.Visite;
import com.queenbee.api.terrain.repository.DeplacementRepository;
import com.queenbee.api.terrain.repository.PhotoVisiteRepository;
import com.queenbee.api.terrain.repository.RecolteRepository;
import com.queenbee.api.terrain.repository.VisiteRepository;
import com.queenbee.api.terrain.service.PhotoStorageService;
import com.queenbee.api.terrain.service.TerrainService;

@ExtendWith(MockitoExtension.class)
class TerrainServiceTest {

    @Mock
    private VisiteRepository visiteRepository;

    @Mock
    private PhotoVisiteRepository photoVisiteRepository;

    @Mock
    private RecolteRepository recolteRepository;

    @Mock
    private DeplacementRepository deplacementRepository;

    @Mock
    private PhotoStorageService photoStorageService;

    @Mock
    private PerimetreService perimetreService;

    @InjectMocks
    private TerrainService terrainService;

    @Test
    void createVisite_plannedVisit_savesAndChecksPerimeter() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        CreateVisiteRequest request = new CreateVisiteRequest(
                null,
                hiveId,
                OrigineVisite.PLANIFICATION,
                LocalDate.of(2026, 5, 10),
                Priorite.HAUTE,
                "Contrôle printemps",
                null,
                null,
                null,
                null,
                null,
                null,
                false
        );

        when(visiteRepository.save(any(Visite.class))).thenAnswer(inv -> {
            Visite v = inv.getArgument(0);
            v.setIdVisite(UUID.randomUUID());
            return v;
        });

        VisiteResponse response = terrainService.createVisite(userId, Role.COORDINATEUR, request);

        verify(perimetreService).assertCanAccessHive(userId, Role.COORDINATEUR, hiveId);
        assertEquals(hiveId, response.idRuche());
        assertEquals(Priorite.HAUTE, response.prioriteVisite());
        assertEquals(1, response.versionVisite());
    }

    @Test
    void createVisite_spontaneousWithoutDateRealisation_throwsBusinessException() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        CreateVisiteRequest request = new CreateVisiteRequest(
                null,
                hiveId,
                OrigineVisite.SPONTANEE,
                null,
                Priorite.NORMALE,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                false
        );

        assertThrows(BusinessException.class,
                () -> terrainService.createVisite(userId, Role.APICULTEUR, request));
    }

    @Test
    void updateVisite_versionMismatch_throwsConflictException() {
        UUID userId = UUID.randomUUID();
        UUID visitId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Visite existing = new Visite();
        existing.setIdVisite(visitId);
        existing.setIdRuche(hiveId);
        existing.setOrigineVisite(OrigineVisite.PLANIFICATION);
        existing.setDatePrevue(LocalDate.of(2026, 5, 10));
        existing.setVersionVisite(3);

        when(visiteRepository.findById(visitId)).thenReturn(Optional.of(existing));

        PatchVisiteRequest request = new PatchVisiteRequest(
                2, null, null, null, null, null, null, null, null, "Updated", null, null
        );

        assertThrows(ConflictException.class,
                () -> terrainService.updateVisite(userId, Role.APICULTEUR, visitId, request));
    }

    @Test
    void validateRecolte_apiculteurRole_throwsAccessDeniedException() {
        UUID userId = UUID.randomUUID();
        UUID recolteId = UUID.randomUUID();
        ValidateRecolteRequest request = new ValidateRecolteRequest(DecisionRecolte.VALIDEE, "OK", 1);

        assertThrows(AccessDeniedException.class,
                () -> terrainService.validateRecolte(userId, Role.APICULTEUR, recolteId, request));
    }

    @Test
    void validateRecolte_versionMismatch_throwsConflictException() {
        UUID userId = UUID.randomUUID();
        UUID recolteId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Recolte recolte = new Recolte();
        recolte.setIdRecolte(recolteId);
        recolte.setIdRuche(hiveId);
        recolte.setDateRecolte(LocalDate.of(2026, 6, 1));
        recolte.setQuantiteKg(new BigDecimal("12.50"));
        recolte.setVersionRecolte(2);

        when(recolteRepository.findById(recolteId)).thenReturn(Optional.of(recolte));

        ValidateRecolteRequest request = new ValidateRecolteRequest(DecisionRecolte.VALIDEE, "OK", 1);

        assertThrows(ConflictException.class,
                () -> terrainService.validateRecolte(userId, Role.COORDINATEUR, recolteId, request));
    }

    @Test
    void validateRecolte_validCoordinator_setsDecisionAndTimestamp() {
        UUID userId = UUID.randomUUID();
        UUID recolteId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Recolte recolte = new Recolte();
        recolte.setIdRecolte(recolteId);
        recolte.setIdRuche(hiveId);
        recolte.setDateRecolte(LocalDate.of(2026, 6, 1));
        recolte.setQuantiteKg(new BigDecimal("12.50"));
        recolte.setVersionRecolte(1);

        when(recolteRepository.findById(recolteId)).thenReturn(Optional.of(recolte));
        when(recolteRepository.save(any(Recolte.class))).thenAnswer(inv -> inv.getArgument(0));

        RecolteResponse response = terrainService.validateRecolte(
                userId,
                Role.COORDINATEUR,
                recolteId,
                new ValidateRecolteRequest(DecisionRecolte.VALIDEE, "Conforme", 1)
        );

        assertEquals(DecisionRecolte.VALIDEE, response.decisionRecolte());
        assertNotNull(response.dateDecision());
        assertEquals("Conforme", response.commentaireDecision());
    }

    @Test
    void uploadInspectionPhoto_storesPhotoAndMetadata() {
        UUID userId = UUID.randomUUID();
        UUID visitId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Visite visit = new Visite();
        visit.setIdVisite(visitId);
        visit.setIdRuche(hiveId);

        when(visiteRepository.findById(visitId)).thenReturn(Optional.of(visit));
        when(photoStorageService.store(any(), any(), any(), any()))
                .thenReturn(new PhotoStorageService.StoredPhoto("visites/" + visitId + "/test.jpg", 4, Instant.now()));
        when(photoVisiteRepository.save(any(PhotoVisite.class))).thenAnswer(inv -> {
            PhotoVisite p = inv.getArgument(0);
            p.setIdPhoto(UUID.randomUUID());
            return p;
        });

        MockMultipartFile file = new MockMultipartFile("file", "test.jpg", "image/jpeg", new byte[]{1, 2, 3, 4});
        PhotoVisiteResponse response = terrainService.uploadInspectionPhoto(userId, Role.APICULTEUR, visitId, file, null);

        assertEquals(4, response.tailleOctets());
        assertEquals(visitId, response.idVisite());
    }

    @Test
    void createDeplacement_validCoordinates_createsGeoPoint() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        Instant start = Instant.parse("2026-06-01T08:00:00Z");
        Instant end = Instant.parse("2026-06-15T18:00:00Z");

        when(deplacementRepository.save(any(Deplacement.class))).thenAnswer(inv -> {
            Deplacement d = inv.getArgument(0);
            d.setIdDeplacement(UUID.randomUUID());
            return d;
        });

        DeplacementResponse response = terrainService.createDeplacement(
                userId,
                Role.COORDINATEUR,
                hiveId,
                new CreateDeplacementRequest(null, start, end, 12.3714, -1.5197)
        );

        assertEquals(12.3714, response.latitude());
        assertEquals(-1.5197, response.longitude());
        assertEquals(hiveId, response.idRuche());
    }
}
