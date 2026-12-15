package com.queenbee.api.admin;

import com.queenbee.api.admin.dto.CreateUserRequest;
import com.queenbee.api.admin.dto.InfrastructureResponse;
import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.DeploiementRepository;
import com.queenbee.api.admin.repository.EnvironnementRepository;
import com.queenbee.api.admin.repository.IncidentRepository;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.admin.repository.ServiceAppRepository;
import com.queenbee.api.admin.service.AdminService;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JournalAuditRepository journalAuditRepository;
    @Mock
    private EnvironnementRepository environnementRepository;
    @Mock
    private ServiceAppRepository serviceAppRepository;
    @Mock
    private DeploiementRepository deploiementRepository;
    @Mock
    private IncidentRepository incidentRepository;

    private AdminService adminService;

    @BeforeEach
    void setUp() {
        adminService = new AdminService(
                jdbcTemplate,
                passwordEncoder,
                journalAuditRepository,
                environnementRepository,
                serviceAppRepository,
                deploiementRepository,
                incidentRepository
        );
    }

    @Test
    void createUser_apiculteurWithoutCooperative_throwsBusinessException() {
        CreateUserRequest req = new CreateUserRequest(
                "api@queenbee.org", null, "SecretPass123", "Diallo", "Awa", "fr", Role.APICULTEUR, null, null
        );

        assertThatThrownBy(() -> adminService.createUser(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("idCooperative");
    }

    @Test
    void createUser_coordinateurWithoutSite_throwsBusinessException() {
        CreateUserRequest req = new CreateUserRequest(
                "coord@queenbee.org", null, "SecretPass123", "Kone", "Moussa", "fr", Role.COORDINATEUR, null, null
        );

        assertThatThrownBy(() -> adminService.createUser(req))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("idSite");
    }

    @Test
    @SuppressWarnings("unchecked")
    void exportAuditCsv_formatsHeaderAndEscapesCommas() {
        JournalAudit entry = new JournalAudit();
        entry.setIdJournal(42L);
        entry.setAction("POST:createAlerte");
        entry.setTypeObjetAudit("Alerte,Test");
        entry.setIdObjetAudit(UUID.randomUUID().toString());
        entry.setHorodatageAudit(Instant.parse("2026-12-03T10:00:00Z"));

        when(journalAuditRepository.findAll(any(Specification.class))).thenReturn(List.of(entry));

        String csv = adminService.exportAuditCsv(null, null);

        assertThat(csv).startsWith("id_journal,action,type_objet_audit,");
        assertThat(csv).contains("42,POST:createAlerte,\"Alerte,Test\",");
    }

    @Test
    void getInfrastructure_aggregatesAllFourRepositories() {
        when(environnementRepository.findAll()).thenReturn(List.of());
        when(serviceAppRepository.findAll()).thenReturn(List.of());
        when(deploiementRepository.findTop20ByOrderByDebutDeploiementDesc()).thenReturn(List.of());
        when(incidentRepository.findByClotureLeIsNullOrderByOuvertLeDesc()).thenReturn(List.of());

        InfrastructureResponse infra = adminService.getInfrastructure();

        assertThat(infra.environnements()).isEmpty();
        assertThat(infra.services()).isEmpty();
        assertThat(infra.derniersDeploiements()).isEmpty();
        assertThat(infra.incidentsOuverts()).isEmpty();
    }
}
