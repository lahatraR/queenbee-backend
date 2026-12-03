package com.queenbee.api.admin.service;

import com.queenbee.api.admin.dto.AuditEntryResponse;
import com.queenbee.api.admin.dto.CreateUserRequest;
import com.queenbee.api.admin.dto.InfrastructureResponse;
import com.queenbee.api.admin.dto.UpdateUserRequest;
import com.queenbee.api.admin.dto.UpdateUserSitesRequest;
import com.queenbee.api.admin.dto.UpdateUserStatusRequest;
import com.queenbee.api.admin.dto.UserAdminResponse;
import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.DeploiementRepository;
import com.queenbee.api.admin.repository.EnvironnementRepository;
import com.queenbee.api.admin.repository.IncidentRepository;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.admin.repository.ServiceAppRepository;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import jakarta.persistence.criteria.Predicate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Administration service for user lifecycle, audit log querying/export, and infrastructure overview.
 */
@Service
public class AdminService {

    private static final RowMapper<UserAdminResponse> USER_ROW_MAPPER = (rs, rowNum) -> {
        Timestamp desactiveTs = rs.getTimestamp("desactive_le");
        Timestamp bloqueTs = rs.getTimestamp("bloque_jusqu_a");
        Timestamp mfaTs = rs.getTimestamp("mfa_activee_le");
        Timestamp creeTs = rs.getTimestamp("compte_cree_le");

        String statut = desactiveTs != null
                ? "DESACTIVE"
                : (bloqueTs != null && bloqueTs.toInstant().isAfter(Instant.now()) ? "BLOQUE" : "ACTIF");

        return new UserAdminResponse(
                rs.getObject("id_utilisateur", UUID.class),
                rs.getString("email"),
                rs.getString("telephone"),
                rs.getString("nom"),
                rs.getString("prenom"),
                rs.getString("langue"),
                Role.valueOf(rs.getString("role")),
                statut,
                mfaTs != null,
                creeTs != null ? creeTs.toInstant() : null,
                desactiveTs != null ? desactiveTs.toInstant() : null
        );
    };

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final JournalAuditRepository journalAuditRepository;
    private final EnvironnementRepository environnementRepository;
    private final ServiceAppRepository serviceAppRepository;
    private final DeploiementRepository deploiementRepository;
    private final IncidentRepository incidentRepository;

    @Autowired
    public AdminService(
            JdbcTemplate jdbcTemplate,
            @Autowired(required = false) PasswordEncoder passwordEncoder,
            JournalAuditRepository journalAuditRepository,
            EnvironnementRepository environnementRepository,
            ServiceAppRepository serviceAppRepository,
            DeploiementRepository deploiementRepository,
            IncidentRepository incidentRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder != null ? passwordEncoder : new BCryptPasswordEncoder();
        this.journalAuditRepository = journalAuditRepository;
        this.environnementRepository = environnementRepository;
        this.serviceAppRepository = serviceAppRepository;
        this.deploiementRepository = deploiementRepository;
        this.incidentRepository = incidentRepository;
    }

    @Transactional(readOnly = true)
    public List<UserAdminResponse> listUsers() {
        return jdbcTemplate.query(
                """
                SELECT id_utilisateur, email, telephone, nom, prenom, langue, role::text AS role,
                       mfa_activee_le, bloque_jusqu_a, compte_cree_le, desactive_le
                FROM queenbee.utilisateur
                ORDER BY compte_cree_le DESC
                """,
                USER_ROW_MAPPER
        );
    }

    @Transactional
    public UserAdminResponse createUser(CreateUserRequest req) {
        String email = req.email().trim().toLowerCase();
        if (req.role() == Role.APICULTEUR && req.idCooperative() == null) {
            throw new BusinessException("idCooperative is required for APICULTEUR");
        }
        if (req.role() == Role.COORDINATEUR && req.idSite() == null) {
            throw new BusinessException("idSite is required for COORDINATEUR");
        }

        UUID userId = UUID.randomUUID();
        String hash = passwordEncoder.encode(req.motDePasse());
        String langue = (req.langue() != null && !req.langue().isBlank()) ? req.langue() : "fr";

        try {
            jdbcTemplate.update(
                    """
                    INSERT INTO queenbee.utilisateur
                        (id_utilisateur, email, telephone, mot_de_passe_hash, nom, prenom, langue, role)
                    VALUES (?, ?, ?, ?, ?, ?, ?, CAST(? AS queenbee.e_role))
                    """,
                    userId, email, req.telephone(), hash, req.nom(), req.prenom(), langue, req.role().name()
            );

            if (req.role() == Role.APICULTEUR) {
                jdbcTemplate.update(
                        "INSERT INTO queenbee.apiculteur (id_utilisateur, role, id_cooperative) VALUES (?, 'APICULTEUR'::queenbee.e_role, ?)",
                        userId, req.idCooperative()
                );
            } else if (req.role() == Role.COORDINATEUR) {
                jdbcTemplate.update(
                        "INSERT INTO queenbee.coordinateur (id_utilisateur, role, id_site) VALUES (?, 'COORDINATEUR'::queenbee.e_role, ?)",
                        userId, req.idSite()
                );
            }
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("User email or site assignment already exists", ex);
        }

        return findUserById(userId);
    }

    @Transactional
    public UserAdminResponse updateUser(UUID userId, UpdateUserRequest req) {
        findUserById(userId);
        jdbcTemplate.update(
                """
                UPDATE queenbee.utilisateur
                SET email = COALESCE(?, email),
                    telephone = COALESCE(?, telephone),
                    nom = COALESCE(?, nom),
                    prenom = COALESCE(?, prenom),
                    langue = COALESCE(?, langue),
                    role = COALESCE(CAST(? AS queenbee.e_role), role)
                WHERE id_utilisateur = ?
                """,
                req.email() != null ? req.email().trim().toLowerCase() : null,
                req.telephone(),
                req.nom(),
                req.prenom(),
                req.langue(),
                req.role() != null ? req.role().name() : null,
                userId
        );
        return findUserById(userId);
    }

    @Transactional
    public UserAdminResponse updateUserStatus(UUID userId, UpdateUserStatusRequest req) {
        findUserById(userId);
        if (Boolean.TRUE.equals(req.actif())) {
            jdbcTemplate.update(
                    "UPDATE queenbee.utilisateur SET desactive_le = NULL, bloque_jusqu_a = NULL, tentatives_echouees = 0 WHERE id_utilisateur = ?",
                    userId
            );
        } else {
            jdbcTemplate.update(
                    "UPDATE queenbee.utilisateur SET desactive_le = now() WHERE id_utilisateur = ?",
                    userId
            );
        }
        return findUserById(userId);
    }

    @Transactional
    public UserAdminResponse updateCoordinatorSite(UUID userId, UpdateUserSitesRequest req) {
        UserAdminResponse user = findUserById(userId);
        if (user.role() != Role.COORDINATEUR) {
            throw new BusinessException(
                    "Site assignment is only applicable to COORDINATEUR users",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_ROLE_FOR_SITE"
            );
        }
        try {
            int updated = jdbcTemplate.update(
                    "UPDATE queenbee.coordinateur SET id_site = ? WHERE id_utilisateur = ?",
                    req.idSite(), userId
            );
            if (updated == 0) {
                jdbcTemplate.update(
                        "INSERT INTO queenbee.coordinateur (id_utilisateur, role, id_site) VALUES (?, 'COORDINATEUR'::queenbee.e_role, ?)",
                        userId, req.idSite()
                );
            }
        } catch (DuplicateKeyException ex) {
            throw new ConflictException("Site already assigned to another coordinator", ex);
        }
        return findUserById(userId);
    }

    @Transactional(readOnly = true)
    public PageResponse<AuditEntryResponse> getAuditLogs(String action, UUID idUtilisateur, Pageable pageable) {
        Specification<JournalAudit> spec = buildAuditSpec(action, idUtilisateur);
        Page<JournalAudit> page = journalAuditRepository.findAll(spec, pageable);
        return PageResponse.from(page, page.getContent().stream().map(AuditEntryResponse::from).toList());
    }

    @Transactional(readOnly = true)
    public String exportAuditCsv(String action, UUID idUtilisateur) {
        Specification<JournalAudit> spec = buildAuditSpec(action, idUtilisateur);
        List<JournalAudit> entries = journalAuditRepository.findAll(spec);
        StringBuilder sb = new StringBuilder();
        sb.append("id_journal,action,type_objet_audit,id_objet_audit,adresse_ip,horodatage_audit,id_utilisateur\n");
        for (JournalAudit e : entries) {
            sb.append(e.getIdJournal()).append(',')
                    .append(csvEscape(e.getAction())).append(',')
                    .append(csvEscape(e.getTypeObjetAudit())).append(',')
                    .append(csvEscape(e.getIdObjetAudit())).append(',')
                    .append(csvEscape(e.getAdresseIp() != null ? e.getAdresseIp().getHostAddress() : "")).append(',')
                    .append(e.getHorodatageAudit() != null ? e.getHorodatageAudit().toString() : "").append(',')
                    .append(e.getIdUtilisateur() != null ? e.getIdUtilisateur().toString() : "")
                    .append('\n');
        }
        return sb.toString();
    }

    @Transactional(readOnly = true)
    public InfrastructureResponse getInfrastructure() {
        return new InfrastructureResponse(
                environnementRepository.findAll(),
                serviceAppRepository.findAll(),
                deploiementRepository.findTop20ByOrderByDebutDeploiementDesc(),
                incidentRepository.findByClotureLeIsNullOrderByOuvertLeDesc()
        );
    }

    private UserAdminResponse findUserById(UUID userId) {
        List<UserAdminResponse> results = jdbcTemplate.query(
                """
                SELECT id_utilisateur, email, telephone, nom, prenom, langue, role::text AS role,
                       mfa_activee_le, bloque_jusqu_a, compte_cree_le, desactive_le
                FROM queenbee.utilisateur
                WHERE id_utilisateur = ?
                """,
                USER_ROW_MAPPER,
                userId
        );
        if (results.isEmpty()) {
            throw new ResourceNotFoundException("Utilisateur", userId);
        }
        return results.getFirst();
    }

    private Specification<JournalAudit> buildAuditSpec(String action, UUID idUtilisateur) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (action != null && !action.isBlank()) {
                predicates.add(cb.like(cb.lower(root.get("action")), "%" + action.toLowerCase() + "%"));
            }
            if (idUtilisateur != null) {
                predicates.add(cb.equal(root.get("idUtilisateur"), idUtilisateur));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String csvEscape(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
