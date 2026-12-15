package com.queenbee.api.terrain.service;

import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateDeplacementRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateInspectionRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateRecolteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.CreateVisiteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.DeplacementResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.PatchVisiteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.PhotoVisiteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.RecolteResponse;
import com.queenbee.api.terrain.dto.TerrainDtos.ValidateRecolteRequest;
import com.queenbee.api.terrain.dto.TerrainDtos.VisiteResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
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

/**
 * Business service for field visits, inspections, photos, harvests, and hive movements.
 */
@Service
public class TerrainService {

    private final VisiteRepository visiteRepository;
    private final PhotoVisiteRepository photoVisiteRepository;
    private final RecolteRepository recolteRepository;
    private final DeplacementRepository deplacementRepository;
    private final PhotoStorageService photoStorageService;
    private final PerimetreService perimetreService;

    public TerrainService(
            VisiteRepository visiteRepository,
            PhotoVisiteRepository photoVisiteRepository,
            RecolteRepository recolteRepository,
            DeplacementRepository deplacementRepository,
            PhotoStorageService photoStorageService,
            PerimetreService perimetreService
    ) {
        this.visiteRepository = visiteRepository;
        this.photoVisiteRepository = photoVisiteRepository;
        this.recolteRepository = recolteRepository;
        this.deplacementRepository = deplacementRepository;
        this.photoStorageService = photoStorageService;
        this.perimetreService = perimetreService;
    }

    @Transactional(readOnly = true)
    public PageResponse<VisiteResponse> listVisites(
            UUID userId,
            Role role,
            UUID idRuche,
            boolean onlyPending,
            Pageable pageable
    ) {
        Page<Visite> page;
        if (idRuche != null) {
            perimetreService.assertCanAccessHive(userId, role, idRuche);
            page = onlyPending
                    ? visiteRepository.findByIdRucheAndDateRealisationIsNullAndVisiteAnnuleeLeIsNull(idRuche, pageable)
                    : visiteRepository.findByIdRuche(idRuche, pageable);
        } else if (perimetreService.hasGlobalAccess(role)) {
            page = onlyPending
                    ? visiteRepository.findByDateRealisationIsNullAndVisiteAnnuleeLeIsNull(pageable)
                    : visiteRepository.findAll(pageable);
        } else {
            Set<UUID> siteIds = perimetreService.getAccessibleSiteIds(userId, role);
            if (siteIds.isEmpty()) {
                return new PageResponse<>(java.util.List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0, true, true);
            }
            page = onlyPending
                    ? visiteRepository.findPendingBySiteIds(siteIds, pageable)
                    : visiteRepository.findAllBySiteIds(siteIds, pageable);
        }
        return PageResponse.from(page, page.getContent().stream().map(VisiteResponse::from).toList());
    }

    @Transactional
    public VisiteResponse createVisite(UUID userId, Role role, CreateVisiteRequest request) {
        perimetreService.assertCanAccessHive(userId, role, request.idRuche());

        Visite visite = new Visite();
        visite.setIdVisite(request.idVisite());
        visite.setIdRuche(request.idRuche());
        visite.setOrigineVisite(request.origineVisite());
        visite.setDatePrevue(request.datePrevue());
        visite.setPrioriteVisite(request.prioriteVisite() != null ? request.prioriteVisite() : Priorite.NORMALE);
        visite.setMotifVisite(request.motifVisite());
        visite.setDateRealisation(request.dateRealisation());
        visite.setEtatGeneral(request.etatGeneral());
        visite.setReinePresente(request.reinePresente());
        visite.setComportement(request.comportement());
        visite.setReservesMiel(request.reservesMiel());
        visite.setObservations(request.observations());
        visite.setAnomalieSignalee(Boolean.TRUE.equals(request.anomalieSignalee()));

        validateVisiteConstraints(visite);
        return VisiteResponse.from(visiteRepository.save(visite));
    }

    @Transactional
    public VisiteResponse updateVisite(UUID userId, Role role, UUID idVisite, PatchVisiteRequest request) {
        Visite visite = visiteRepository.findById(idVisite)
                .orElseThrow(() -> new ResourceNotFoundException("Visite", idVisite));
        perimetreService.assertCanAccessHive(userId, role, visite.getIdRuche());

        if (!Objects.equals(request.versionVisite(), visite.getVersionVisite())) {
            throw new ConflictException(
                    "Version conflict on visite " + idVisite
                            + ": expected " + visite.getVersionVisite()
                            + ", got " + request.versionVisite()
            );
        }

        if (request.datePrevue() != null) {
            visite.setDatePrevue(request.datePrevue());
        }
        if (request.prioriteVisite() != null) {
            visite.setPrioriteVisite(request.prioriteVisite());
        }
        if (request.motifVisite() != null) {
            visite.setMotifVisite(request.motifVisite());
        }
        if (request.dateRealisation() != null) {
            visite.setDateRealisation(request.dateRealisation());
        }
        if (request.etatGeneral() != null) {
            visite.setEtatGeneral(request.etatGeneral());
        }
        if (request.reinePresente() != null) {
            visite.setReinePresente(request.reinePresente());
        }
        if (request.comportement() != null) {
            visite.setComportement(request.comportement());
        }
        if (request.reservesMiel() != null) {
            visite.setReservesMiel(request.reservesMiel());
        }
        if (request.observations() != null) {
            visite.setObservations(request.observations());
        }
        if (request.anomalieSignalee() != null) {
            visite.setAnomalieSignalee(request.anomalieSignalee());
        }
        if (Boolean.TRUE.equals(request.annuler())) {
            if (visite.getDateRealisation() != null) {
                throw new BusinessException("Cannot cancel an already completed visit");
            }
            visite.setVisiteAnnuleeLe(Instant.now());
        }

        validateVisiteConstraints(visite);
        return VisiteResponse.from(visiteRepository.save(visite));
    }

    @Transactional
    public VisiteResponse createInspection(UUID userId, Role role, CreateInspectionRequest request) {
        perimetreService.assertCanAccessHive(userId, role, request.idRuche());

        Visite visite = new Visite();
        visite.setIdVisite(request.idVisite());
        visite.setIdRuche(request.idRuche());
        visite.setOrigineVisite(request.origineVisite() != null ? request.origineVisite() : OrigineVisite.SPONTANEE);
        visite.setDateRealisation(request.dateRealisation() != null ? request.dateRealisation() : Instant.now());
        visite.setEtatGeneral(request.etatGeneral());
        visite.setReinePresente(request.reinePresente());
        visite.setComportement(request.comportement());
        visite.setReservesMiel(request.reservesMiel());
        visite.setObservations(request.observations());
        visite.setAnomalieSignalee(Boolean.TRUE.equals(request.anomalieSignalee()));

        validateVisiteConstraints(visite);
        return VisiteResponse.from(visiteRepository.save(visite));
    }

    @Transactional(readOnly = true)
    public PageResponse<VisiteResponse> listInspectionsForHive(UUID userId, Role role, UUID idRuche, Pageable pageable) {
        perimetreService.assertCanAccessHive(userId, role, idRuche);
        Page<Visite> page = visiteRepository.findByIdRucheAndDateRealisationIsNotNull(idRuche, pageable);
        return PageResponse.from(page, page.getContent().stream().map(VisiteResponse::from).toList());
    }

    @Transactional
    public PhotoVisiteResponse uploadInspectionPhoto(
            UUID userId,
            Role role,
            UUID idVisite,
            MultipartFile file,
            Instant priseLe
    ) {
        Visite visite = visiteRepository.findById(idVisite)
                .orElseThrow(() -> new ResourceNotFoundException("Visite", idVisite));
        perimetreService.assertCanAccessHive(userId, role, visite.getIdRuche());

        if (file == null || file.isEmpty()) {
            throw new BusinessException("Photo file must not be empty", HttpStatus.BAD_REQUEST, "EMPTY_PHOTO");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BusinessException("Failed to read uploaded photo", HttpStatus.BAD_REQUEST, "INVALID_PHOTO");
        }

        PhotoStorageService.StoredPhoto stored = photoStorageService.store(
                idVisite,
                file.getOriginalFilename(),
                file.getContentType(),
                bytes
        );

        PhotoVisite photo = new PhotoVisite();
        photo.setIdVisite(idVisite);
        photo.setCleStockage(stored.storageKey());
        photo.setTailleOctets(stored.sizeBytes());
        photo.setPriseLe(priseLe);
        photo.setTeleverseeLe(stored.uploadedAt());

        return PhotoVisiteResponse.from(photoVisiteRepository.save(photo));
    }

    @Transactional
    public RecolteResponse createRecolte(UUID userId, Role role, CreateRecolteRequest request) {
        perimetreService.assertCanAccessHive(userId, role, request.idRuche());

        if (request.quantiteKg() == null || request.quantiteKg().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Harvest quantity must be non-negative");
        }

        Recolte recolte = new Recolte();
        recolte.setIdRecolte(request.idRecolte());
        recolte.setIdRuche(request.idRuche());
        recolte.setDateRecolte(request.dateRecolte());
        recolte.setQuantiteKg(request.quantiteKg());

        return RecolteResponse.from(recolteRepository.save(recolte));
    }

    @Transactional(readOnly = true)
    public PageResponse<RecolteResponse> listRecoltes(
            UUID userId,
            Role role,
            UUID idRuche,
            DecisionRecolte decision,
            Pageable pageable
    ) {
        Page<Recolte> page;
        if (idRuche != null) {
            perimetreService.assertCanAccessHive(userId, role, idRuche);
            page = decision != null
                    ? recolteRepository.findByIdRucheAndDecisionRecolte(idRuche, decision, pageable)
                    : recolteRepository.findByIdRuche(idRuche, pageable);
        } else if (perimetreService.hasGlobalAccess(role)) {
            page = decision != null
                    ? recolteRepository.findByDecisionRecolte(decision, pageable)
                    : recolteRepository.findAll(pageable);
        } else {
            Set<UUID> siteIds = perimetreService.getAccessibleSiteIds(userId, role);
            if (siteIds.isEmpty()) {
                return new PageResponse<>(java.util.List.of(), pageable.getPageNumber(), pageable.getPageSize(), 0, 0, true, true);
            }
            page = recolteRepository.findAllBySiteIds(siteIds, pageable);
        }
        return PageResponse.from(page, page.getContent().stream().map(RecolteResponse::from).toList());
    }

    @Transactional
    public RecolteResponse validateRecolte(
            UUID userId,
            Role role,
            UUID idRecolte,
            ValidateRecolteRequest request
    ) {
        if (role == Role.APICULTEUR) {
            throw new AccessDeniedException("Beekeepers cannot validate harvests");
        }

        Recolte recolte = recolteRepository.findById(idRecolte)
                .orElseThrow(() -> new ResourceNotFoundException("Recolte", idRecolte));
        perimetreService.assertCanAccessHive(userId, role, recolte.getIdRuche());

        if (!Objects.equals(request.versionRecolte(), recolte.getVersionRecolte())) {
            throw new ConflictException(
                    "Version conflict on recolte " + idRecolte
                            + ": expected " + recolte.getVersionRecolte()
                            + ", got " + request.versionRecolte()
            );
        }

        recolte.setDecisionRecolte(request.decisionRecolte());
        recolte.setDateDecision(Instant.now());
        recolte.setCommentaireDecision(request.commentaireDecision());

        return RecolteResponse.from(recolteRepository.save(recolte));
    }

    @Transactional
    public DeplacementResponse createDeplacement(
            UUID userId,
            Role role,
            UUID idRuche,
            CreateDeplacementRequest request
    ) {
        perimetreService.assertCanAccessHive(userId, role, idRuche);

        if (request.dateFinDeplacement() != null
                && request.dateFinDeplacement().isBefore(request.dateDebutDeplacement())) {
            throw new BusinessException("Movement end date must be on or after start date");
        }

        Deplacement deplacement = new Deplacement();
        deplacement.setIdDeplacement(request.idDeplacement());
        deplacement.setIdRuche(idRuche);
        deplacement.setDateDebutDeplacement(request.dateDebutDeplacement());
        deplacement.setDateFinDeplacement(request.dateFinDeplacement());
        deplacement.setPositionDestination(GeoUtils.createPoint(request.longitude(), request.latitude()));

        return DeplacementResponse.from(deplacementRepository.save(deplacement));
    }

    static void validateVisiteConstraints(Visite visite) {
        if (visite.getOrigineVisite() == OrigineVisite.SPONTANEE && visite.getDateRealisation() == null) {
            throw new BusinessException("Spontaneous visits must have dateRealisation");
        }
        if ((visite.getOrigineVisite() == OrigineVisite.PLANIFICATION
                || visite.getOrigineVisite() == OrigineVisite.SUITE_ALERTE)
                && visite.getDatePrevue() == null) {
            throw new BusinessException("Planned or alert-triggered visits must have datePrevue");
        }
        if (visite.getDateRealisation() != null && visite.getVisiteAnnuleeLe() != null) {
            throw new BusinessException("A visit cannot be both completed and cancelled");
        }
        if (visite.getDateRealisation() != null && (
                visite.getEtatGeneral() == null
                        || visite.getReinePresente() == null
                        || visite.getComportement() == null
                        || visite.getReservesMiel() == null
        )) {
            throw new BusinessException("Completed visits require etatGeneral, reinePresente, comportement, and reservesMiel");
        }
    }
}
