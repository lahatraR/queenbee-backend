package com.queenbee.api.ruche;

import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import com.queenbee.api.referentiel.repository.SiteRepository;
import com.queenbee.api.referentiel.repository.TypeRucheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.queenbee.api.ruche.dto.CreateRucheRequest;
import com.queenbee.api.ruche.dto.PredictionResponse;
import com.queenbee.api.ruche.dto.RucheResponse;
import com.queenbee.api.ruche.dto.UpdateRucheRequest;
import com.queenbee.api.ruche.entity.Prediction;
import com.queenbee.api.ruche.entity.Ruche;
import com.queenbee.api.ruche.entity.StatutRuche;
import com.queenbee.api.ruche.entity.TypePrediction;
import com.queenbee.api.ruche.repository.PredictionRepository;
import com.queenbee.api.ruche.repository.RucheRepository;
import com.queenbee.api.ruche.service.RucheService;

@ExtendWith(MockitoExtension.class)
class RucheServiceTest {

    @Mock
    private RucheRepository rucheRepository;
    @Mock
    private PredictionRepository predictionRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private TypeRucheRepository typeRucheRepository;
    @Mock
    private PerimetreService perimetreService;

    private RucheService rucheService;

    private final UUID userId = UUID.fromString("b0000000-0000-4000-8000-000000000001");
    private final UUID siteId = UUID.fromString("a1000000-0000-4000-8000-000000000001");
    private final UUID typeRucheId = UUID.fromString("a4000000-0000-4000-8000-000000000001");
    private final UUID rucheId = UUID.fromString("a5000000-0000-4000-8000-000000000001");

    @BeforeEach
    void setUp() {
        rucheService = new RucheService(
                rucheRepository, predictionRepository, siteRepository, typeRucheRepository, perimetreService);
    }

    private Ruche sampleRuche() {
        return new Ruche(
                rucheId,
                "SN-CASA-014",
                GeoUtils.createPoint(-16.2833, 12.5833),
                50,
                StatutRuche.ACTIVE,
                LocalDate.of(2026, 11, 1),
                siteId,
                typeRucheId,
                userId
        );
    }

    @Test
    void listRuches_gestionnaire_returnsAll() {
        Pageable pageable = PageRequest.of(0, 20);
        when(perimetreService.hasGlobalAccess(Role.GESTIONNAIRE)).thenReturn(true);
        when(rucheRepository.findAll(pageable)).thenReturn(new PageImpl<>(List.of(sampleRuche()), pageable, 1));

        PageResponse<RucheResponse> result = rucheService.listRuches(userId, Role.GESTIONNAIRE, null, pageable);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).codeRuche()).isEqualTo("SN-CASA-014");
    }

    @Test
    void listRuches_apiculteur_filtersByApiculteur() {
        Pageable pageable = PageRequest.of(0, 20);
        when(perimetreService.hasGlobalAccess(Role.APICULTEUR)).thenReturn(false);
        when(rucheRepository.findByIdApiculteur(userId, pageable))
                .thenReturn(new PageImpl<>(List.of(sampleRuche()), pageable, 1));

        PageResponse<RucheResponse> result = rucheService.listRuches(userId, Role.APICULTEUR, null, pageable);

        assertThat(result.content()).hasSize(1);
        verify(rucheRepository).findByIdApiculteur(userId, pageable);
    }

    @Test
    void listRuches_coordinateur_filtersByAccessibleSites() {
        Pageable pageable = PageRequest.of(0, 20);
        when(perimetreService.hasGlobalAccess(Role.COORDINATEUR)).thenReturn(false);
        when(perimetreService.getAccessibleSiteIds(userId, Role.COORDINATEUR)).thenReturn(Set.of(siteId));
        when(rucheRepository.findByIdSiteIn(Set.of(siteId), pageable))
                .thenReturn(new PageImpl<>(List.of(sampleRuche()), pageable, 1));

        PageResponse<RucheResponse> result = rucheService.listRuches(userId, Role.COORDINATEUR, null, pageable);

        assertThat(result.content()).hasSize(1);
        verify(rucheRepository).findByIdSiteIn(Set.of(siteId), pageable);
    }

    @Test
    void getRucheById_deniedWhenOutsidePerimeter() {
        when(rucheRepository.findById(rucheId)).thenReturn(Optional.of(sampleRuche()));
        doThrow(new AccessDeniedException("denied")).when(perimetreService)
                .assertCanAccessHive(userId, Role.APICULTEUR, rucheId);

        assertThatThrownBy(() -> rucheService.getRucheById(userId, Role.APICULTEUR, rucheId))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getRucheByQrCode_returnsHive() {
        when(rucheRepository.findByCodeRuche("SN-CASA-014")).thenReturn(Optional.of(sampleRuche()));

        RucheResponse response = rucheService.getRucheByQrCode(userId, Role.GESTIONNAIRE, "SN-CASA-014");

        assertThat(response.idRuche()).isEqualTo(rucheId);
        assertThat(response.longitude()).isEqualTo(-16.2833);
        assertThat(response.latitude()).isEqualTo(12.5833);
        verify(perimetreService).assertCanAccessHive(userId, Role.GESTIONNAIRE, rucheId);
    }

    @Test
    void createRuche_duplicateCode_throwsConflict() {
        CreateRucheRequest request = new CreateRucheRequest(
                "SN-CASA-014", -16.2833, 12.5833, 50, StatutRuche.ACTIVE,
                LocalDate.of(2026, 11, 1), siteId, typeRucheId, userId);
        when(rucheRepository.existsByCodeRuche("SN-CASA-014")).thenReturn(true);

        assertThatThrownBy(() -> rucheService.createRuche(userId, Role.COORDINATEUR, request))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createRuche_success() {
        CreateRucheRequest request = new CreateRucheRequest(
                "SN-CASA-014", -16.2833, 12.5833, 50, StatutRuche.ACTIVE,
                LocalDate.of(2026, 11, 1), siteId, typeRucheId, userId);
        when(rucheRepository.existsByCodeRuche("SN-CASA-014")).thenReturn(false);
        when(siteRepository.existsById(siteId)).thenReturn(true);
        when(typeRucheRepository.existsById(typeRucheId)).thenReturn(true);
        when(rucheRepository.save(any(Ruche.class))).thenReturn(sampleRuche());

        RucheResponse response = rucheService.createRuche(userId, Role.APICULTEUR, request);

        assertThat(response.codeRuche()).isEqualTo("SN-CASA-014");
        verify(perimetreService).assertCanAccessSite(userId, Role.APICULTEUR, siteId);
    }

    @Test
    void updateRuche_notFound_throwsResourceNotFound() {
        when(rucheRepository.findById(rucheId)).thenReturn(Optional.empty());

        UpdateRucheRequest request = new UpdateRucheRequest(
                null, null, null, 80, null, null, null, null, null);

        assertThatThrownBy(() -> rucheService.updateRuche(userId, Role.GESTIONNAIRE, rucheId, request))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getPredictions_returnsOrderedList() {
        Prediction prediction = new Prediction(
                TypePrediction.RISQUE_ESSAIMAGE,
                new BigDecimal("0.7800"),
                new BigDecimal("0.710"),
                "essaimage-v2.0",
                Instant.parse("2027-03-14T09:00:00Z"),
                rucheId
        );
        when(rucheRepository.existsById(rucheId)).thenReturn(true);
        when(predictionRepository.findByIdRucheOrderByCalculeeLeDesc(rucheId)).thenReturn(List.of(prediction));

        List<PredictionResponse> result = rucheService.getPredictions(userId, Role.COORDINATEUR, rucheId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).typePrediction()).isEqualTo(TypePrediction.RISQUE_ESSAIMAGE);
        verify(perimetreService).assertCanAccessHive(userId, Role.COORDINATEUR, rucheId);
    }
}
