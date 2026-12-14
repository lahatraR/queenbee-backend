package com.queenbee.api.terrain.controller;

import com.queenbee.api.common.PageResponse;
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
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.Instant;
import java.util.UUID;
import com.queenbee.api.terrain.entity.DecisionRecolte;
import com.queenbee.api.terrain.service.TerrainService;

/**
 * REST controller for field operations: visits, inspections, photos, harvests, and hive movements.
 */
@RestController
@RequestMapping("/api/v1")
public class TerrainController {

    private final TerrainService terrainService;

    public TerrainController(TerrainService terrainService) {
        this.terrainService = terrainService;
    }

    @GetMapping("/visites")
    public ResponseEntity<PageResponse<VisiteResponse>> listVisites(
            Authentication authentication,
            @RequestParam(name = "idRuche", required = false) UUID idRuche,
            @RequestParam(name = "aFaire", defaultValue = "false") boolean onlyPending,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listVisites(
                extractUserId(authentication),
                extractRole(authentication),
                idRuche,
                onlyPending,
                pageable
        ));
    }

    @PostMapping("/visites")
    public ResponseEntity<VisiteResponse> createVisite(
            Authentication authentication,
            @Valid @RequestBody CreateVisiteRequest request
    ) {
        VisiteResponse created = terrainService.createVisite(
                extractUserId(authentication),
                extractRole(authentication),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/visites/{id}")
    public ResponseEntity<VisiteResponse> updateVisite(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody PatchVisiteRequest request
    ) {
        return ResponseEntity.ok(terrainService.updateVisite(
                extractUserId(authentication),
                extractRole(authentication),
                id,
                request
        ));
    }

    @PostMapping("/inspections")
    public ResponseEntity<VisiteResponse> createInspection(
            Authentication authentication,
            @Valid @RequestBody CreateInspectionRequest request
    ) {
        VisiteResponse created = terrainService.createInspection(
                extractUserId(authentication),
                extractRole(authentication),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/ruches/{id}/inspections")
    public ResponseEntity<PageResponse<VisiteResponse>> listHiveInspections(
            Authentication authentication,
            @PathVariable UUID id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listInspectionsForHive(
                extractUserId(authentication),
                extractRole(authentication),
                id,
                pageable
        ));
    }

    @PostMapping(value = "/inspections/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoVisiteResponse> uploadInspectionPhoto(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "priseLe", required = false) Instant priseLe
    ) {
        PhotoVisiteResponse uploaded = terrainService.uploadInspectionPhoto(
                extractUserId(authentication),
                extractRole(authentication),
                id,
                file,
                priseLe
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(uploaded);
    }

    @PostMapping("/recoltes")
    public ResponseEntity<RecolteResponse> createRecolte(
            Authentication authentication,
            @Valid @RequestBody CreateRecolteRequest request
    ) {
        RecolteResponse created = terrainService.createRecolte(
                extractUserId(authentication),
                extractRole(authentication),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/recoltes")
    public ResponseEntity<PageResponse<RecolteResponse>> listRecoltes(
            Authentication authentication,
            @RequestParam(name = "idRuche", required = false) UUID idRuche,
            @RequestParam(name = "decision", required = false) DecisionRecolte decision,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listRecoltes(
                extractUserId(authentication),
                extractRole(authentication),
                idRuche,
                decision,
                pageable
        ));
    }

    @PatchMapping("/recoltes/{id}/validation")
    public ResponseEntity<RecolteResponse> validateRecolte(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody ValidateRecolteRequest request
    ) {
        return ResponseEntity.ok(terrainService.validateRecolte(
                extractUserId(authentication),
                extractRole(authentication),
                id,
                request
        ));
    }

    @PostMapping("/ruches/{id}/deplacements")
    public ResponseEntity<DeplacementResponse> createDeplacement(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody CreateDeplacementRequest request
    ) {
        DeplacementResponse created = terrainService.createDeplacement(
                extractUserId(authentication),
                extractRole(authentication),
                id,
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    static UUID extractUserId(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new AccessDeniedException("Authentication required");
        }
        try {
            return UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Authenticated principal is not a valid user UUID");
        }
    }

    static Role extractRole(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Authentication required");
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String name = authority.getAuthority();
            if (name != null && name.startsWith("ROLE_")) {
                name = name.substring(5);
            }
            if (name != null) {
                try {
                    return Role.valueOf(name);
                } catch (IllegalArgumentException ignored) {
                    // Ignore non-role authorities
                }
            }
        }
        throw new AccessDeniedException("No valid QueenBee role authority found");
    }
}
