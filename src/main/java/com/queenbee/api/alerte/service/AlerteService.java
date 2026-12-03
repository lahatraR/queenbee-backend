package com.queenbee.api.alerte.service;

import com.queenbee.api.alerte.dto.AlerteResponse;
import com.queenbee.api.alerte.dto.CreateAlerteRequest;
import com.queenbee.api.alerte.dto.SeuilResponse;
import com.queenbee.api.alerte.dto.SignalementRequest;
import com.queenbee.api.alerte.dto.UpdateAlerteRequest;
import com.queenbee.api.alerte.dto.UpsertSeuilRequest;
import com.queenbee.api.alerte.entity.Alerte;
import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.SeuilAlerte;
import com.queenbee.api.alerte.entity.SourceAlerte;
import com.queenbee.api.alerte.entity.TypeAlerte;
import com.queenbee.api.alerte.repository.AlerteRepository;
import com.queenbee.api.alerte.repository.SeuilAlerteRepository;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Business service for alert lifecycle, field signalements, and threshold configuration.
 */
@Service
public class AlerteService {

    private final AlerteRepository alerteRepository;
    private final SeuilAlerteRepository seuilAlerteRepository;
    private final NotificationService notificationService;
    private final PerimetreService perimetreService;
    private final JdbcTemplate jdbcTemplate;

    public AlerteService(
            AlerteRepository alerteRepository,
            SeuilAlerteRepository seuilAlerteRepository,
            NotificationService notificationService,
            PerimetreService perimetreService,
            JdbcTemplate jdbcTemplate) {
        this.alerteRepository = alerteRepository;
        this.seuilAlerteRepository = seuilAlerteRepository;
        this.notificationService = notificationService;
        this.perimetreService = perimetreService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public PageResponse<AlerteResponse> listAlertes(
            UUID userId,
            Role role,
            TypeAlerte type,
            Gravite gravite,
            Boolean ouverte,
            UUID idRuche,
            Pageable pageable) {

        List<UUID> scopedHiveIds = null;
        if (!perimetreService.hasGlobalAccess(role)) {
            if (idRuche != null) {
                perimetreService.assertCanAccessHive(userId, role, idRuche);
            } else {
                scopedHiveIds = resolveAccessibleHiveIds(userId, role);
                if (scopedHiveIds.isEmpty()) {
                    return PageResponse.from(Page.empty(pageable));
                }
            }
        }

        final List<UUID> hiveFilter = scopedHiveIds;
        Specification<Alerte> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null) {
                predicates.add(cb.equal(root.get("typeAlerte"), type));
            }
            if (gravite != null) {
                predicates.add(cb.equal(root.get("graviteAlerte"), gravite));
            }
            if (ouverte != null) {
                predicates.add(ouverte
                        ? cb.isNull(root.get("clotureeLe"))
                        : cb.isNotNull(root.get("clotureeLe")));
            }
            if (idRuche != null) {
                predicates.add(cb.equal(root.get("idRuche"), idRuche));
            } else if (hiveFilter != null) {
                predicates.add(root.get("idRuche").in(hiveFilter));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        Page<Alerte> page = alerteRepository.findAll(spec, pageable);
        return PageResponse.from(page, page.getContent().stream().map(AlerteResponse::from).toList());
    }

    @Transactional
    public AlerteResponse updateAlerte(UUID alerteId, UUID userId, Role role, UpdateAlerteRequest req) {
        Alerte alerte = alerteRepository.findById(alerteId)
                .orElseThrow(() -> new ResourceNotFoundException("Alerte", alerteId));

        perimetreService.assertCanAccessHive(userId, role, alerte.getIdRuche());

        if (role == Role.APICULTEUR) {
            throw new AccessDeniedException("Only coordinators, managers, or administrators can acknowledge or close alerts");
        }

        Instant now = Instant.now();
        if (Boolean.TRUE.equals(req.prendreEnCharge()) && alerte.getIdPrisEnChargePar() == null) {
            alerte.setIdPrisEnChargePar(userId);
            alerte.setPriseEnChargeLe(now);
        }

        if (req.issueAlerte() != null) {
            if (alerte.getClotureeLe() != null) {
                throw new BusinessException("Alert is already closed", HttpStatus.CONFLICT, "ALERT_ALREADY_CLOSED");
            }
            if (alerte.getIdPrisEnChargePar() == null) {
                alerte.setIdPrisEnChargePar(userId);
                alerte.setPriseEnChargeLe(now);
            }
            alerte.setIssueAlerte(req.issueAlerte());
            alerte.setClotureeLe(now);
            alerte.setCommentaireCloture(req.commentaireCloture());
        } else if (req.commentaireCloture() != null) {
            alerte.setCommentaireCloture(req.commentaireCloture());
        }

        return AlerteResponse.from(alerteRepository.save(alerte));
    }

    @Transactional
    public AlerteResponse createSignalement(UUID userId, Role role, SignalementRequest req) {
        perimetreService.assertCanAccessHive(userId, role, req.idRuche());

        Alerte alerte = new Alerte();
        alerte.setIdRuche(req.idRuche());
        alerte.setTypeAlerte(req.typeAlerte());
        alerte.setSourceAlerte(SourceAlerte.SUPERVISION);
        alerte.setGraviteAlerte(req.graviteAlerte() != null ? req.graviteAlerte() : Gravite.MOYENNE);
        alerte.setMessageAlerte(req.messageAlerte());
        alerte.setRecommandation(req.recommandation());
        alerte.setDeclencheeLe(Instant.now());

        Alerte saved = alerteRepository.save(alerte);
        notificationService.dispatchForAlert(saved);
        return AlerteResponse.from(saved);
    }

    @Transactional
    public AlerteResponse createAlerte(UUID userId, Role role, CreateAlerteRequest req) {
        if (role == Role.APICULTEUR) {
            throw new AccessDeniedException("Use /api/v1/alertes/signalements for field reports");
        }
        perimetreService.assertCanAccessHive(userId, role, req.idRuche());

        if (req.sourceAlerte() == SourceAlerte.MODELE_IA && req.niveauConfiance() == null) {
            throw new BusinessException("niveauConfiance is required when sourceAlerte is MODELE_IA");
        }

        Alerte alerte = new Alerte();
        alerte.setIdRuche(req.idRuche());
        alerte.setTypeAlerte(req.typeAlerte());
        alerte.setSourceAlerte(req.sourceAlerte());
        alerte.setGraviteAlerte(req.graviteAlerte());
        alerte.setNiveauConfiance(req.niveauConfiance());
        alerte.setMessageAlerte(req.messageAlerte());
        alerte.setRecommandation(req.recommandation());
        alerte.setDeclencheeLe(Instant.now());

        Alerte saved = alerteRepository.save(alerte);
        notificationService.dispatchForAlert(saved);
        return AlerteResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<SeuilResponse> getSeuils(UUID siteId) {
        List<SeuilAlerte> seuils = siteId != null
                ? seuilAlerteRepository.findByIdSite(siteId)
                : seuilAlerteRepository.findAll();
        return seuils.stream().map(SeuilResponse::from).toList();
    }

    @Transactional
    public SeuilResponse upsertSeuil(UpsertSeuilRequest req) {
        SeuilAlerte seuil = seuilAlerteRepository
                .findByIdTypeRucheAndIdSiteAndIdParametre(req.idTypeRuche(), req.idSite(), req.idParametre())
                .orElseGet(SeuilAlerte::new);

        seuil.setIdTypeRuche(req.idTypeRuche());
        seuil.setIdSite(req.idSite());
        seuil.setIdParametre(req.idParametre());
        seuil.setValeurSeuil(req.valeurSeuil());
        seuil.setActifSeuil(req.actifSeuil() == null || req.actifSeuil());

        return SeuilResponse.from(seuilAlerteRepository.save(seuil));
    }

    private List<UUID> resolveAccessibleHiveIds(UUID userId, Role role) {
        if (role == Role.APICULTEUR) {
            return jdbcTemplate.queryForList(
                    "SELECT id_ruche FROM queenbee.ruche WHERE id_apiculteur = ?",
                    UUID.class,
                    userId
            );
        }
        Set<UUID> siteIds = perimetreService.getAccessibleSiteIds(userId, role);
        if (siteIds.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", siteIds.stream().map(id -> "?").toList());
        return jdbcTemplate.queryForList(
                "SELECT id_ruche FROM queenbee.ruche WHERE id_site IN (" + placeholders + ")",
                UUID.class,
                siteIds.toArray()
        );
    }
}
