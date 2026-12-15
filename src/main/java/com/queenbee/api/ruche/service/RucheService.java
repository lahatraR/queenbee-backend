package com.queenbee.api.ruche.service;

import com.queenbee.api.common.ConflictException;
import com.queenbee.api.common.GeoUtils;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.common.Role;
import com.queenbee.api.referentiel.repository.SiteRepository;
import com.queenbee.api.referentiel.repository.TypeRucheRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import com.queenbee.api.ruche.dto.CreateRucheRequest;
import com.queenbee.api.ruche.dto.PredictionResponse;
import com.queenbee.api.ruche.dto.RucheResponse;
import com.queenbee.api.ruche.dto.UpdateRucheRequest;
import com.queenbee.api.ruche.entity.Ruche;
import com.queenbee.api.ruche.entity.StatutRuche;
import com.queenbee.api.ruche.repository.PredictionRepository;
import com.queenbee.api.ruche.repository.RucheRepository;

@Service
@Transactional(readOnly = true)
public class RucheService {

    private final RucheRepository rucheRepository;
    private final PredictionRepository predictionRepository;
    private final SiteRepository siteRepository;
    private final TypeRucheRepository typeRucheRepository;
    private final PerimetreService perimetreService;

    public RucheService(RucheRepository rucheRepository,
                        PredictionRepository predictionRepository,
                        SiteRepository siteRepository,
                        TypeRucheRepository typeRucheRepository,
                        PerimetreService perimetreService) {
        this.rucheRepository = rucheRepository;
        this.predictionRepository = predictionRepository;
        this.siteRepository = siteRepository;
        this.typeRucheRepository = typeRucheRepository;
        this.perimetreService = perimetreService;
    }

    public PageResponse<RucheResponse> listRuches(UUID userId, Role role, UUID siteId, Pageable pageable) {
        if (siteId != null) {
            perimetreService.assertCanAccessSite(userId, role, siteId);
            return PageResponse.from(rucheRepository.findByIdSite(siteId, pageable).map(RucheResponse::from));
        }
        if (perimetreService.hasGlobalAccess(role)) {
            return PageResponse.from(rucheRepository.findAll(pageable).map(RucheResponse::from));
        }
        if (role == Role.APICULTEUR) {
            return PageResponse.from(rucheRepository.findByIdApiculteur(userId, pageable).map(RucheResponse::from));
        }
        Set<UUID> accessibleSiteIds = perimetreService.getAccessibleSiteIds(userId, role);
        if (accessibleSiteIds.isEmpty()) {
            return PageResponse.from(Page.empty(pageable));
        }
        return PageResponse.from(rucheRepository.findByIdSiteIn(accessibleSiteIds, pageable).map(RucheResponse::from));
    }

    public RucheResponse getRucheById(UUID userId, Role role, UUID id) {
        Ruche ruche = rucheRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ruche", id));
        perimetreService.assertCanAccessHive(userId, role, id);
        return RucheResponse.from(ruche);
    }

    public RucheResponse getRucheByQrCode(UUID userId, Role role, String code) {
        Ruche ruche = rucheRepository.findByCodeRuche(code)
                .orElseThrow(() -> new ResourceNotFoundException("Ruche", code));
        perimetreService.assertCanAccessHive(userId, role, ruche.getIdRuche());
        return RucheResponse.from(ruche);
    }

    @Transactional
    public RucheResponse createRuche(UUID userId, Role role, CreateRucheRequest request) {
        perimetreService.assertCanAccessSite(userId, role, request.idSite());
        if (role == Role.APICULTEUR && !userId.equals(request.idApiculteur())) {
            throw new AccessDeniedException("An apiculteur can only create hives assigned to themselves");
        }
        if (rucheRepository.existsByCodeRuche(request.codeRuche())) {
            throw new ConflictException("Ruche code already exists: " + request.codeRuche());
        }
        if (!siteRepository.existsById(request.idSite())) {
            throw new ResourceNotFoundException("Site", request.idSite());
        }
        if (!typeRucheRepository.existsById(request.idTypeRuche())) {
            throw new ResourceNotFoundException("TypeRuche", request.idTypeRuche());
        }

        Ruche ruche = new Ruche(
                null,
                request.codeRuche(),
                GeoUtils.createPoint(request.longitude(), request.latitude()),
                request.rayonTolerance() != null ? request.rayonTolerance() : 50,
                request.statutRuche() != null ? request.statutRuche() : StatutRuche.ACTIVE,
                request.dateInstallationRuche(),
                request.idSite(),
                request.idTypeRuche(),
                request.idApiculteur()
        );
        return RucheResponse.from(rucheRepository.save(ruche));
    }

    @Transactional
    public RucheResponse updateRuche(UUID userId, Role role, UUID id, UpdateRucheRequest request) {
        Ruche ruche = rucheRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ruche", id));
        perimetreService.assertCanAccessHive(userId, role, id);

        if (request.codeRuche() != null && !request.codeRuche().equals(ruche.getCodeRuche())) {
            if (rucheRepository.existsByCodeRuche(request.codeRuche())) {
                throw new ConflictException("Ruche code already exists: " + request.codeRuche());
            }
            ruche.setCodeRuche(request.codeRuche());
        }
        if (request.longitude() != null && request.latitude() != null) {
            ruche.setPositionReference(GeoUtils.createPoint(request.longitude(), request.latitude()));
        }
        if (request.rayonTolerance() != null) {
            ruche.setRayonTolerance(request.rayonTolerance());
        }
        if (request.statutRuche() != null) {
            ruche.setStatutRuche(request.statutRuche());
        }
        if (request.dateInstallationRuche() != null) {
            ruche.setDateInstallationRuche(request.dateInstallationRuche());
        }
        if (request.idSite() != null && !request.idSite().equals(ruche.getIdSite())) {
            perimetreService.assertCanAccessSite(userId, role, request.idSite());
            if (!siteRepository.existsById(request.idSite())) {
                throw new ResourceNotFoundException("Site", request.idSite());
            }
            ruche.setIdSite(request.idSite());
        }
        if (request.idTypeRuche() != null && !request.idTypeRuche().equals(ruche.getIdTypeRuche())) {
            if (!typeRucheRepository.existsById(request.idTypeRuche())) {
                throw new ResourceNotFoundException("TypeRuche", request.idTypeRuche());
            }
            ruche.setIdTypeRuche(request.idTypeRuche());
        }
        if (request.idApiculteur() != null && !request.idApiculteur().equals(ruche.getIdApiculteur())) {
            if (role == Role.APICULTEUR) {
                throw new AccessDeniedException("An apiculteur cannot reassign a hive to another apiculteur");
            }
            ruche.setIdApiculteur(request.idApiculteur());
        }

        return RucheResponse.from(rucheRepository.save(ruche));
    }

    public List<PredictionResponse> getPredictions(UUID userId, Role role, UUID rucheId) {
        if (!rucheRepository.existsById(rucheId)) {
            throw new ResourceNotFoundException("Ruche", rucheId);
        }
        perimetreService.assertCanAccessHive(userId, role, rucheId);
        return predictionRepository.findByIdRucheOrderByCalculeeLeDesc(rucheId)
                .stream()
                .map(PredictionResponse::from)
                .toList();
    }
}
