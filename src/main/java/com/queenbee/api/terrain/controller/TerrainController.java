package com.queenbee.api.terrain.controller;

import com.queenbee.api.common.PageResponse;
import com.queenbee.api.security.AuthenticatedUser;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(name = "idRuche", required = false) UUID idRuche,
            @RequestParam(name = "aFaire", defaultValue = "false") boolean onlyPending,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listVisites(
                user.id(),
                user.role(),
                idRuche,
                onlyPending,
                pageable
        ));
    }

    @PostMapping("/visites")
    public ResponseEntity<VisiteResponse> createVisite(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateVisiteRequest request
    ) {
        VisiteResponse created = terrainService.createVisite(
                user.id(),
                user.role(),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/visites/{id}")
    public ResponseEntity<VisiteResponse> updateVisite(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody PatchVisiteRequest request
    ) {
        return ResponseEntity.ok(terrainService.updateVisite(
                user.id(),
                user.role(),
                id,
                request
        ));
    }

    @PostMapping("/inspections")
    public ResponseEntity<VisiteResponse> createInspection(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateInspectionRequest request
    ) {
        VisiteResponse created = terrainService.createInspection(
                user.id(),
                user.role(),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/ruches/{id}/inspections")
    public ResponseEntity<PageResponse<VisiteResponse>> listHiveInspections(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listInspectionsForHive(
                user.id(),
                user.role(),
                id,
                pageable
        ));
    }

    @PostMapping(value = "/inspections/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<PhotoVisiteResponse> uploadInspectionPhoto(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestPart("file") MultipartFile file,
            @RequestParam(name = "priseLe", required = false) Instant priseLe
    ) {
        PhotoVisiteResponse uploaded = terrainService.uploadInspectionPhoto(
                user.id(),
                user.role(),
                id,
                file,
                priseLe
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(uploaded);
    }

    @PostMapping("/recoltes")
    public ResponseEntity<RecolteResponse> createRecolte(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody CreateRecolteRequest request
    ) {
        RecolteResponse created = terrainService.createRecolte(
                user.id(),
                user.role(),
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping("/recoltes")
    public ResponseEntity<PageResponse<RecolteResponse>> listRecoltes(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(name = "idRuche", required = false) UUID idRuche,
            @RequestParam(name = "decision", required = false) DecisionRecolte decision,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(terrainService.listRecoltes(
                user.id(),
                user.role(),
                idRuche,
                decision,
                pageable
        ));
    }

    @PatchMapping("/recoltes/{id}/validation")
    public ResponseEntity<RecolteResponse> validateRecolte(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody ValidateRecolteRequest request
    ) {
        return ResponseEntity.ok(terrainService.validateRecolte(
                user.id(),
                user.role(),
                id,
                request
        ));
    }

    @PostMapping("/ruches/{id}/deplacements")
    public ResponseEntity<DeplacementResponse> createDeplacement(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody CreateDeplacementRequest request
    ) {
        DeplacementResponse created = terrainService.createDeplacement(
                user.id(),
                user.role(),
                id,
                request
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
