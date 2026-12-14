package com.queenbee.api.ruche.controller;

import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.Role;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import com.queenbee.api.ruche.dto.CreateRucheRequest;
import com.queenbee.api.ruche.dto.MesureResponse;
import com.queenbee.api.ruche.dto.PredictionResponse;
import com.queenbee.api.ruche.dto.RucheResponse;
import com.queenbee.api.ruche.dto.UpdateRucheRequest;
import com.queenbee.api.ruche.service.MesureService;
import com.queenbee.api.ruche.service.RucheService;

@RestController
@RequestMapping("/api/v1/ruches")
public class RucheController {

    private final RucheService rucheService;
    private final MesureService mesureService;

    public RucheController(RucheService rucheService, MesureService mesureService) {
        this.rucheService = rucheService;
        this.mesureService = mesureService;
    }

    @GetMapping
    public PageResponse<RucheResponse> listRuches(
            Authentication authentication,
            @RequestParam(required = false) UUID siteId,
            @PageableDefault(size = 20, sort = "codeRuche") Pageable pageable) {
        return rucheService.listRuches(extractUserId(authentication), extractRole(authentication), siteId, pageable);
    }

    @GetMapping("/{id}")
    public RucheResponse getRuche(Authentication authentication, @PathVariable UUID id) {
        return rucheService.getRucheById(extractUserId(authentication), extractRole(authentication), id);
    }

    @GetMapping("/qr/{code}")
    public RucheResponse getRucheByQr(Authentication authentication, @PathVariable String code) {
        return rucheService.getRucheByQrCode(extractUserId(authentication), extractRole(authentication), code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RucheResponse createRuche(Authentication authentication, @Valid @RequestBody CreateRucheRequest request) {
        return rucheService.createRuche(extractUserId(authentication), extractRole(authentication), request);
    }

    @PutMapping("/{id}")
    public RucheResponse updateRuche(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRucheRequest request) {
        return rucheService.updateRuche(extractUserId(authentication), extractRole(authentication), id, request);
    }

    @GetMapping("/{id}/mesures")
    public List<MesureResponse> getMesures(
            Authentication authentication,
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant a,
            @RequestParam(required = false) String pas) {
        return mesureService.getMesures(extractUserId(authentication), extractRole(authentication), id, de, a, pas);
    }

    @GetMapping("/{id}/predictions")
    public List<PredictionResponse> getPredictions(Authentication authentication, @PathVariable UUID id) {
        return rucheService.getPredictions(extractUserId(authentication), extractRole(authentication), id);
    }

    private UUID extractUserId(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Unauthenticated");
        }
        if (authentication.getPrincipal() instanceof UUID uuid) {
            return uuid;
        }
        try {
            return UUID.fromString(authentication.getName());
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid user principal");
        }
    }

    private Role extractRole(Authentication authentication) {
        if (authentication == null) {
            throw new AccessDeniedException("Unauthenticated");
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(auth -> auth.startsWith("ROLE_") ? auth.substring(5) : auth)
                .map(name -> {
                    try {
                        return Role.valueOf(name);
                    } catch (IllegalArgumentException ex) {
                        return null;
                    }
                })
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new AccessDeniedException("Missing valid role authority"));
    }
}
