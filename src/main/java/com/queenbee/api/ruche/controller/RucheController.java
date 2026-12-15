package com.queenbee.api.ruche.controller;

import com.queenbee.api.common.PageResponse;
import com.queenbee.api.security.AuthenticatedUser;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) UUID siteId,
            @PageableDefault(size = 20, sort = "codeRuche") Pageable pageable) {
        return rucheService.listRuches(user.id(), user.role(), siteId, pageable);
    }

    @GetMapping("/{id}")
    public RucheResponse getRuche(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return rucheService.getRucheById(user.id(), user.role(), id);
    }

    @GetMapping("/qr/{code}")
    public RucheResponse getRucheByQr(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable String code) {
        return rucheService.getRucheByQrCode(user.id(), user.role(), code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RucheResponse createRuche(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CreateRucheRequest request) {
        return rucheService.createRuche(user.id(), user.role(), request);
    }

    @PutMapping("/{id}")
    public RucheResponse updateRuche(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateRucheRequest request) {
        return rucheService.updateRuche(user.id(), user.role(), id, request);
    }

    @GetMapping("/{id}/mesures")
    public List<MesureResponse> getMesures(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant a,
            @RequestParam(required = false) String pas) {
        return mesureService.getMesures(user.id(), user.role(), id, de, a, pas);
    }

    @GetMapping("/{id}/predictions")
    public List<PredictionResponse> getPredictions(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return rucheService.getPredictions(user.id(), user.role(), id);
    }
}
