package com.queenbee.api.sync.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import com.queenbee.api.sync.dto.SyncDtos.ConflitSyncResponse;
import com.queenbee.api.sync.dto.SyncDtos.ResolveConflitRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPullResponse;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushItem;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushResponse;
import com.queenbee.api.terrain.entity.Comportement;
import com.queenbee.api.terrain.entity.Deplacement;
import com.queenbee.api.terrain.repository.DeplacementRepository;
import com.queenbee.api.terrain.entity.EtatColonie;
import com.queenbee.api.terrain.entity.NiveauReserve;
import com.queenbee.api.terrain.entity.OrigineVisite;
import com.queenbee.api.terrain.entity.PresenceReine;
import com.queenbee.api.terrain.entity.Priorite;
import com.queenbee.api.terrain.entity.Recolte;
import com.queenbee.api.terrain.repository.RecolteRepository;
import com.queenbee.api.terrain.dto.TerrainDtos.DeplacementResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.RecolteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.VisiteResponse;
import com.queenbee.api.terrain.entity.Visite;
import com.queenbee.api.terrain.repository.VisiteRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import com.queenbee.api.sync.entity.ConflitSync;
import com.queenbee.api.sync.entity.Synchronisation;
import com.queenbee.api.sync.entity.TypeObjetConflit;
import com.queenbee.api.sync.repository.ConflitSyncRepository;
import com.queenbee.api.sync.repository.SynchronisationRepository;

/**
 * Service handling offline mobile/edge synchronization (push, pull, and conflict resolution).
 */
@Service
public class SyncService {

    public static final int MAX_PUSH_BATCH_SIZE = 50;

    private final SynchronisationRepository synchronisationRepository;
    private final ConflitSyncRepository conflitSyncRepository;
    private final VisiteRepository visiteRepository;
    private final RecolteRepository recolteRepository;
    private final DeplacementRepository deplacementRepository;
    private final PerimetreService perimetreService;

    public SyncService(
            SynchronisationRepository synchronisationRepository,
            ConflitSyncRepository conflitSyncRepository,
            VisiteRepository visiteRepository,
            RecolteRepository recolteRepository,
            DeplacementRepository deplacementRepository,
            PerimetreService perimetreService
    ) {
        this.synchronisationRepository = synchronisationRepository;
        this.conflitSyncRepository = conflitSyncRepository;
        this.visiteRepository = visiteRepository;
        this.recolteRepository = recolteRepository;
        this.deplacementRepository = deplacementRepository;
        this.perimetreService = perimetreService;
    }

    @Transactional
    public SyncPushResponse push(UUID userId, Role role, SyncPushRequest request) {
        Optional<Synchronisation> existingSync = synchronisationRepository.findById(request.idSynchronisation());
        if (existingSync.isPresent()) {
            Synchronisation sync = existingSync.get();
            List<ConflitSyncResponse> existingConflicts = conflitSyncRepository
                    .findByIdSynchronisation(sync.getIdSynchronisation())
                    .stream()
                    .map(ConflitSyncResponse::from)
                    .toList();
            return new SyncPushResponse(
                    sync.getIdSynchronisation(),
                    true,
                    sync.getDebutSynchro(),
                    sync.getFinSynchro(),
                    sync.getNbRecus(),
                    sync.getNbRejetes(),
                    existingConflicts
            );
        }

        boolean hasAppareil = request.idAppareil() != null;
        boolean hasEnvironnement = request.idEnvironnement() != null;
        if (hasAppareil == hasEnvironnement) {
            throw new BusinessException(
                    "Exactly one of idAppareil or idEnvironnement must be provided",
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SYNC_ORIGIN"
            );
        }
        if (request.items().size() > MAX_PUSH_BATCH_SIZE) {
            throw new BusinessException(
                    "Sync push batch size must not exceed " + MAX_PUSH_BATCH_SIZE,
                    HttpStatus.BAD_REQUEST,
                    "BATCH_TOO_LARGE"
            );
        }

        Instant start = Instant.now();
        Synchronisation sync = new Synchronisation();
        sync.setIdSynchronisation(request.idSynchronisation());
        sync.setDebutSynchro(start);
        sync.setIdAppareil(request.idAppareil());
        sync.setIdEnvironnement(request.idEnvironnement());
        sync.setNbRecus(request.items().size());
        sync.setNbRejetes(0);
        sync = synchronisationRepository.save(sync);

        List<ConflitSync> conflicts = new ArrayList<>();
        for (SyncPushItem item : request.items()) {
            ConflitSync conflict = processItem(userId, role, sync.getIdSynchronisation(), item);
            if (conflict != null) {
                conflicts.add(conflitSyncRepository.save(conflict));
            }
        }

        sync.setNbRejetes(conflicts.size());
        sync.setFinSynchro(Instant.now());
        sync = synchronisationRepository.save(sync);

        return new SyncPushResponse(
                sync.getIdSynchronisation(),
                false,
                sync.getDebutSynchro(),
                sync.getFinSynchro(),
                sync.getNbRecus(),
                sync.getNbRejetes(),
                conflicts.stream().map(ConflitSyncResponse::from).toList()
        );
    }

    @Transactional(readOnly = true)
    public SyncPullResponse pull(UUID userId, Role role, Instant curseur, List<TypeObjetConflit> entites) {
        Set<TypeObjetConflit> requested = (entites == null || entites.isEmpty())
                ? EnumSet.allOf(TypeObjetConflit.class)
                : EnumSet.copyOf(entites);

        boolean global = perimetreService.hasGlobalAccess(role);
        Set<UUID> siteIds = global ? Set.of() : perimetreService.getAccessibleSiteIds(userId, role);

        List<VisiteResponse> visites = List.of();
        List<RecolteResponse> recoltes = List.of();
        List<DeplacementResponse> deplacements = List.of();

        if (global || !siteIds.isEmpty()) {
            if (requested.contains(TypeObjetConflit.VISITE)) {
                List<Visite> rows = global
                        ? visiteRepository.findForSyncPull(curseur)
                        : visiteRepository.findForSyncPullBySiteIds(siteIds, curseur);
                visites = rows.stream().map(VisiteResponse::from).toList();
            }
            if (requested.contains(TypeObjetConflit.RECOLTE)) {
                List<Recolte> rows = global
                        ? recolteRepository.findForSyncPull(curseur)
                        : recolteRepository.findForSyncPullBySiteIds(siteIds, curseur);
                recoltes = rows.stream().map(RecolteResponse::from).toList();
            }
            if (requested.contains(TypeObjetConflit.DEPLACEMENT)) {
                List<Deplacement> rows = global
                        ? deplacementRepository.findForSyncPull(curseur)
                        : deplacementRepository.findForSyncPullBySiteIds(siteIds, curseur);
                deplacements = rows.stream().map(DeplacementResponse::from).toList();
            }
        }

        return new SyncPullResponse(Instant.now(), visites, recoltes, deplacements);
    }

    @Transactional(readOnly = true)
    public PageResponse<ConflitSyncResponse> listConflits(boolean unresolvedOnly, Pageable pageable) {
        Page<ConflitSync> page = unresolvedOnly
                ? conflitSyncRepository.findByResolutionIsNull(pageable)
                : conflitSyncRepository.findAll(pageable);
        return PageResponse.from(page, page.getContent().stream().map(ConflitSyncResponse::from).toList());
    }

    @Transactional
    public ConflitSyncResponse resolveConflit(UUID idConflit, ResolveConflitRequest request) {
        ConflitSync conflit = conflitSyncRepository.findById(idConflit)
                .orElseThrow(() -> new ResourceNotFoundException("ConflitSync", idConflit));

        if (conflit.getResolution() != null) {
            throw new ConflictException("Sync conflict already resolved: " + idConflit);
        }

        conflit.setResolution(request.resolution());
        conflit.setResoluLe(Instant.now());
        return ConflitSyncResponse.from(conflitSyncRepository.save(conflit));
    }

    private ConflitSync processItem(UUID userId, Role role, UUID idSync, SyncPushItem item) {
        return switch (item.typeObjet()) {
            case VISITE -> processVisite(userId, role, idSync, item);
            case RECOLTE -> processRecolte(userId, role, idSync, item);
            case DEPLACEMENT -> processDeplacement(userId, role, idSync, item);
        };
    }

    private ConflitSync processVisite(UUID userId, Role role, UUID idSync, SyncPushItem item) {
        Optional<Visite> existingOpt = visiteRepository.findById(item.idObjet());
        JsonNode payload = item.payload();

        if (existingOpt.isPresent()) {
            Visite existing = existingOpt.get();
            perimetreService.assertCanAccessHive(userId, role, existing.getIdRuche());
            if (!Objects.equals(item.versionClient(), existing.getVersionVisite())) {
                return buildConflict(idSync, TypeObjetConflit.VISITE, item.idObjet(),
                        item.versionClient(), existing.getVersionVisite());
            }
            applyVisitePayload(existing, payload);
            visiteRepository.save(existing);
            return null;
        }

        UUID idRuche = requireUuid(payload, "idRuche");
        perimetreService.assertCanAccessHive(userId, role, idRuche);
        Visite created = new Visite();
        created.setIdVisite(item.idObjet());
        created.setIdRuche(idRuche);
        created.setVersionVisite(item.versionClient());
        applyVisitePayload(created, payload);
        visiteRepository.save(created);
        return null;
    }

    private ConflitSync processRecolte(UUID userId, Role role, UUID idSync, SyncPushItem item) {
        Optional<Recolte> existingOpt = recolteRepository.findById(item.idObjet());
        JsonNode payload = item.payload();

        if (existingOpt.isPresent()) {
            Recolte existing = existingOpt.get();
            perimetreService.assertCanAccessHive(userId, role, existing.getIdRuche());
            if (!Objects.equals(item.versionClient(), existing.getVersionRecolte())) {
                return buildConflict(idSync, TypeObjetConflit.RECOLTE, item.idObjet(),
                        item.versionClient(), existing.getVersionRecolte());
            }
            applyRecoltePayload(existing, payload);
            recolteRepository.save(existing);
            return null;
        }

        UUID idRuche = requireUuid(payload, "idRuche");
        perimetreService.assertCanAccessHive(userId, role, idRuche);
        Recolte created = new Recolte();
        created.setIdRecolte(item.idObjet());
        created.setIdRuche(idRuche);
        created.setVersionRecolte(item.versionClient());
        applyRecoltePayload(created, payload);
        recolteRepository.save(created);
        return null;
    }

    private ConflitSync processDeplacement(UUID userId, Role role, UUID idSync, SyncPushItem item) {
        Optional<Deplacement> existingOpt = deplacementRepository.findById(item.idObjet());
        JsonNode payload = item.payload();

        if (existingOpt.isPresent()) {
            Deplacement existing = existingOpt.get();
            perimetreService.assertCanAccessHive(userId, role, existing.getIdRuche());
            if (!Objects.equals(item.versionClient(), existing.getVersionDeplacement())) {
                return buildConflict(idSync, TypeObjetConflit.DEPLACEMENT, item.idObjet(),
                        item.versionClient(), existing.getVersionDeplacement());
            }
            applyDeplacementPayload(existing, payload);
            deplacementRepository.save(existing);
            return null;
        }

        UUID idRuche = requireUuid(payload, "idRuche");
        perimetreService.assertCanAccessHive(userId, role, idRuche);
        Deplacement created = new Deplacement();
        created.setIdDeplacement(item.idObjet());
        created.setIdRuche(idRuche);
        created.setVersionDeplacement(item.versionClient());
        applyDeplacementPayload(created, payload);
        deplacementRepository.save(created);
        return null;
    }

    private static ConflitSync buildConflict(
            UUID idSync,
            TypeObjetConflit type,
            UUID idObjet,
            Integer versionClient,
            Integer versionServeur
    ) {
        ConflitSync conflict = new ConflitSync();
        conflict.setIdSynchronisation(idSync);
        conflict.setTypeObjetConflit(type);
        conflict.setIdObjetConflit(idObjet);
        conflict.setVersionClient(versionClient);
        conflict.setVersionServeur(versionServeur);
        conflict.setDetecteLe(Instant.now());
        return conflict;
    }

    private static void applyVisitePayload(Visite visite, JsonNode payload) {
        if (payload.hasNonNull("origineVisite")) {
            visite.setOrigineVisite(OrigineVisite.valueOf(payload.get("origineVisite").asText()));
        }
        if (payload.hasNonNull("datePrevue")) {
            visite.setDatePrevue(LocalDate.parse(payload.get("datePrevue").asText()));
        }
        if (payload.hasNonNull("prioriteVisite")) {
            visite.setPrioriteVisite(Priorite.valueOf(payload.get("prioriteVisite").asText()));
        }
        if (payload.hasNonNull("motifVisite")) {
            visite.setMotifVisite(payload.get("motifVisite").asText());
        }
        if (payload.hasNonNull("dateRealisation")) {
            visite.setDateRealisation(Instant.parse(payload.get("dateRealisation").asText()));
        }
        if (payload.hasNonNull("etatGeneral")) {
            visite.setEtatGeneral(EtatColonie.valueOf(payload.get("etatGeneral").asText()));
        }
        if (payload.hasNonNull("reinePresente")) {
            visite.setReinePresente(PresenceReine.valueOf(payload.get("reinePresente").asText()));
        }
        if (payload.hasNonNull("comportement")) {
            visite.setComportement(Comportement.valueOf(payload.get("comportement").asText()));
        }
        if (payload.hasNonNull("reservesMiel")) {
            visite.setReservesMiel(NiveauReserve.valueOf(payload.get("reservesMiel").asText()));
        }
        if (payload.hasNonNull("observations")) {
            visite.setObservations(payload.get("observations").asText());
        }
        if (payload.hasNonNull("anomalieSignalee")) {
            visite.setAnomalieSignalee(payload.get("anomalieSignalee").asBoolean());
        }
        if (payload.hasNonNull("visiteAnnuleeLe")) {
            visite.setVisiteAnnuleeLe(Instant.parse(payload.get("visiteAnnuleeLe").asText()));
        }
    }

    private static void applyRecoltePayload(Recolte recolte, JsonNode payload) {
        if (payload.hasNonNull("dateRecolte")) {
            recolte.setDateRecolte(LocalDate.parse(payload.get("dateRecolte").asText()));
        }
        if (payload.hasNonNull("quantiteKg")) {
            recolte.setQuantiteKg(new BigDecimal(payload.get("quantiteKg").asText()));
        }
    }

    private static void applyDeplacementPayload(Deplacement deplacement, JsonNode payload) {
        if (payload.hasNonNull("dateDebutDeplacement")) {
            deplacement.setDateDebutDeplacement(Instant.parse(payload.get("dateDebutDeplacement").asText()));
        }
        if (payload.hasNonNull("dateFinDeplacement")) {
            deplacement.setDateFinDeplacement(Instant.parse(payload.get("dateFinDeplacement").asText()));
        }
        if (payload.hasNonNull("longitude") && payload.hasNonNull("latitude")) {
            deplacement.setPositionDestination(GeoUtils.createPoint(
                    payload.get("longitude").asDouble(),
                    payload.get("latitude").asDouble()
            ));
        }
        if (payload.hasNonNull("deplacementAnnuleLe")) {
            deplacement.setDeplacementAnnuleLe(Instant.parse(payload.get("deplacementAnnuleLe").asText()));
        }
    }

    private static UUID requireUuid(JsonNode payload, String field) {
        if (payload == null || !payload.hasNonNull(field)) {
            throw new BusinessException("Missing required field: " + field, HttpStatus.BAD_REQUEST, "MISSING_FIELD");
        }
        return UUID.fromString(payload.get(field).asText());
    }
}
