package com.queenbee.api.ruche;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.queenbee.api.ruche.dto.MesureResponse;
import com.queenbee.api.ruche.entity.Mesure;
import com.queenbee.api.ruche.repository.MesureRepository;
import com.queenbee.api.ruche.repository.RucheRepository;
import com.queenbee.api.ruche.service.MesureService;

@ExtendWith(MockitoExtension.class)
class MesureServiceTest {

    @Mock
    private MesureRepository mesureRepository;
    @Mock
    private RucheRepository rucheRepository;
    @Mock
    private PerimetreService perimetreService;

    private MesureService mesureService;

    private final UUID userId = UUID.fromString("b0000000-0000-4000-8000-000000000001");
    private final UUID rucheId = UUID.fromString("a5000000-0000-4000-8000-000000000001");

    @BeforeEach
    void setUp() {
        mesureService = new MesureService(mesureRepository, rucheRepository, perimetreService);
    }

    @Test
    void getMesures_raw_returnsMeasurements() {
        Instant de = Instant.parse("2027-03-14T07:00:00Z");
        Instant a = Instant.parse("2027-03-14T09:00:00Z");
        Mesure m1 = new Mesure(
                Instant.parse("2027-03-14T07:45:00Z"), 1001,
                GeoUtils.createPoint(-16.2833, 12.5833),
                new BigDecimal("34.60"), new BigDecimal("34.70"), new BigDecimal("26.40"),
                new BigDecimal("57.00"), new BigDecimal("0.740"), 92, rucheId
        );
        when(rucheRepository.existsById(rucheId)).thenReturn(true);
        when(mesureRepository.findByIdRucheAndHorodatageMesureBetweenOrderByHorodatageMesureAsc(rucheId, de, a))
                .thenReturn(List.of(m1));

        List<MesureResponse> result = mesureService.getMesures(userId, Role.APICULTEUR, rucheId, de, a, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).compteurTrame()).isEqualTo(1001);
        verify(perimetreService).assertCanAccessHive(userId, Role.APICULTEUR, rucheId);
    }

    @Test
    void getMesures_downsampledByHour_aggregatesBuckets() {
        Instant de = Instant.parse("2027-03-14T08:00:00Z");
        Instant a = Instant.parse("2027-03-14T09:00:00Z");
        Mesure m1 = new Mesure(
                Instant.parse("2027-03-14T08:10:00Z"), 1001, null,
                new BigDecimal("34.00"), new BigDecimal("34.00"), new BigDecimal("26.00"),
                new BigDecimal("50.00"), new BigDecimal("0.700"), 90, rucheId
        );
        Mesure m2 = new Mesure(
                Instant.parse("2027-03-14T08:40:00Z"), 1002, null,
                new BigDecimal("36.00"), new BigDecimal("35.00"), new BigDecimal("28.00"),
                new BigDecimal("60.00"), new BigDecimal("0.800"), 92, rucheId
        );
        when(rucheRepository.existsById(rucheId)).thenReturn(true);
        when(mesureRepository.findByIdRucheAndHorodatageMesureBetweenOrderByHorodatageMesureAsc(rucheId, de, a))
                .thenReturn(List.of(m1, m2));

        List<MesureResponse> result = mesureService.getMesures(userId, Role.GESTIONNAIRE, rucheId, de, a, "1h");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).poidsKg()).isEqualByComparingTo("35.00");
        assertThat(result.get(0).batteriePct()).isEqualTo(91);
        assertThat(result.get(0).horodatageMesure()).isEqualTo(Instant.parse("2027-03-14T08:00:00Z"));
    }

    @Test
    void getMesures_invalidRange_throwsBusinessException() {
        Instant de = Instant.parse("2027-03-14T10:00:00Z");
        Instant a = Instant.parse("2027-03-14T09:00:00Z");
        when(rucheRepository.existsById(rucheId)).thenReturn(true);

        assertThatThrownBy(() -> mesureService.getMesures(userId, Role.GESTIONNAIRE, rucheId, de, a, null))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void ingestIdempotent_skipsDuplicateFrame() {
        Instant ts = Instant.parse("2027-03-14T08:00:00Z");
        when(rucheRepository.existsById(rucheId)).thenReturn(true);
        when(mesureRepository.existsByIdRucheAndHorodatageMesureAndCompteurTrame(rucheId, ts, 1001))
                .thenReturn(true);

        Optional<Mesure> result = mesureService.ingestIdempotent(
                rucheId, ts, 1001, -16.2833, 12.5833,
                new BigDecimal("34.50"), null, null, null, null, 90);

        assertThat(result).isEmpty();
        verify(mesureRepository, never()).save(any());
    }

    @Test
    void ingestIdempotent_unknownHive_throwsResourceNotFound() {
        Instant ts = Instant.parse("2027-03-14T08:00:00Z");
        when(rucheRepository.existsById(rucheId)).thenReturn(false);

        assertThatThrownBy(() -> mesureService.ingestIdempotent(
                rucheId, ts, 1001, null, null, null, null, null, null, null, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void ingestIdempotent_newFrame_savesMesure() {
        Instant ts = Instant.parse("2027-03-14T08:00:00Z");
        when(rucheRepository.existsById(rucheId)).thenReturn(true);
        when(mesureRepository.existsByIdRucheAndHorodatageMesureAndCompteurTrame(rucheId, ts, 1001))
                .thenReturn(false);
        when(mesureRepository.save(any(Mesure.class))).thenAnswer(inv -> inv.getArgument(0));

        Optional<Mesure> result = mesureService.ingestIdempotent(
                rucheId, ts, 1001, -16.2833, 12.5833,
                new BigDecimal("34.50"), new BigDecimal("34.80"), new BigDecimal("26.50"),
                new BigDecimal("58.00"), new BigDecimal("0.750"), 91);

        assertThat(result).isPresent();
        assertThat(result.get().getIdRuche()).isEqualTo(rucheId);
        assertThat(result.get().getCompteurTrame()).isEqualTo(1001);
        assertThat(result.get().getPositionMesure()).isNotNull();
    }
}
