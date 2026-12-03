package com.queenbee.api.alerte;

import com.queenbee.api.alerte.dto.AlerteResponse;
import com.queenbee.api.alerte.dto.CreateAlerteRequest;
import com.queenbee.api.alerte.dto.SeuilResponse;
import com.queenbee.api.alerte.dto.SignalementRequest;
import com.queenbee.api.alerte.dto.UpdateAlerteRequest;
import com.queenbee.api.alerte.dto.UpsertSeuilRequest;
import com.queenbee.api.alerte.entity.Alerte;
import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.IssueAlerte;
import com.queenbee.api.alerte.entity.SeuilAlerte;
import com.queenbee.api.alerte.entity.SourceAlerte;
import com.queenbee.api.alerte.entity.TypeAlerte;
import com.queenbee.api.alerte.repository.AlerteRepository;
import com.queenbee.api.alerte.repository.SeuilAlerteRepository;
import com.queenbee.api.alerte.service.AlerteService;
import com.queenbee.api.alerte.service.NotificationService;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlerteServiceTest {

    @Mock
    private AlerteRepository alerteRepository;
    @Mock
    private SeuilAlerteRepository seuilAlerteRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private PerimetreService perimetreService;
    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private AlerteService alerteService;

    @Test
    void createSignalement_savesSupervisionAlertAndDispatchesNotifications() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        SignalementRequest req = new SignalementRequest(
                hiveId, TypeAlerte.ESSAIMAGE, null, "Essaim observe pres de la ruche", "Verifier la reine"
        );

        when(alerteRepository.save(any(Alerte.class))).thenAnswer(inv -> {
            Alerte a = inv.getArgument(0);
            a.setIdAlerte(UUID.randomUUID());
            return a;
        });

        AlerteResponse response = alerteService.createSignalement(userId, Role.APICULTEUR, req);

        assertThat(response.sourceAlerte()).isEqualTo(SourceAlerte.SUPERVISION);
        assertThat(response.graviteAlerte()).isEqualTo(Gravite.MOYENNE);
        assertThat(response.statutAlerte()).isEqualTo("NOUVELLE");
        verify(perimetreService).assertCanAccessHive(userId, Role.APICULTEUR, hiveId);
        verify(notificationService).dispatchForAlert(any(Alerte.class));
    }

    @Test
    void createAlerte_aiSourceWithoutConfidence_throwsBusinessException() {
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();
        CreateAlerteRequest req = new CreateAlerteRequest(
                hiveId, TypeAlerte.ESSAIMAGE, SourceAlerte.MODELE_IA, Gravite.ELEVEE, null, "Risque IA", null
        );

        assertThatThrownBy(() -> alerteService.createAlerte(userId, Role.COORDINATEUR, req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("niveauConfiance");
    }

    @Test
    void updateAlerte_byApiculteur_throwsAccessDenied() {
        UUID alerteId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Alerte alerte = new Alerte();
        alerte.setIdAlerte(alerteId);
        alerte.setIdRuche(hiveId);
        when(alerteRepository.findById(alerteId)).thenReturn(Optional.of(alerte));

        assertThatThrownBy(() -> alerteService.updateAlerte(
                alerteId, userId, Role.APICULTEUR, new UpdateAlerteRequest(true, null, null)))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateAlerte_closeByCoordinator_setsOwnershipAndClosureTimestamps() {
        UUID alerteId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID hiveId = UUID.randomUUID();

        Alerte alerte = new Alerte();
        alerte.setIdAlerte(alerteId);
        alerte.setIdRuche(hiveId);
        alerte.setTypeAlerte(TypeAlerte.CANICULE);
        alerte.setSourceAlerte(SourceAlerte.SEUIL);
        alerte.setGraviteAlerte(Gravite.CRITIQUE);
        alerte.setDeclencheeLe(Instant.now().minusSeconds(300));

        when(alerteRepository.findById(alerteId)).thenReturn(Optional.of(alerte));
        when(alerteRepository.save(any(Alerte.class))).thenAnswer(inv -> inv.getArgument(0));

        AlerteResponse response = alerteService.updateAlerte(
                alerteId,
                userId,
                Role.COORDINATEUR,
                new UpdateAlerteRequest(true, IssueAlerte.TRAITEE, "Ombrage installe")
        );

        assertThat(response.idPrisEnChargePar()).isEqualTo(userId);
        assertThat(response.priseEnChargeLe()).isNotNull();
        assertThat(response.clotureeLe()).isNotNull();
        assertThat(response.issueAlerte()).isEqualTo(IssueAlerte.TRAITEE);
        assertThat(response.statutAlerte()).isEqualTo("TRAITEE");
    }

    @Test
    void upsertSeuil_updatesExistingThreshold() {
        UUID typeId = UUID.randomUUID();
        UUID siteId = UUID.randomUUID();
        UUID paramId = UUID.randomUUID();

        SeuilAlerte existing = new SeuilAlerte();
        existing.setIdSeuil(UUID.randomUUID());
        existing.setIdTypeRuche(typeId);
        existing.setIdSite(siteId);
        existing.setIdParametre(paramId);
        existing.setValeurSeuil(new BigDecimal("35.000"));

        when(seuilAlerteRepository.findByIdTypeRucheAndIdSiteAndIdParametre(typeId, siteId, paramId))
                .thenReturn(Optional.of(existing));
        when(seuilAlerteRepository.save(any(SeuilAlerte.class))).thenAnswer(inv -> inv.getArgument(0));

        SeuilResponse result = alerteService.upsertSeuil(
                new UpsertSeuilRequest(typeId, siteId, paramId, new BigDecimal("38.500"), true)
        );

        assertThat(result.valeurSeuil()).isEqualByComparingTo("38.500");
        assertThat(result.actifSeuil()).isTrue();
    }
}
