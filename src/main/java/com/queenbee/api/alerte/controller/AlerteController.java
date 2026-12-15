package com.queenbee.api.alerte.controller;

import com.queenbee.api.alerte.dto.AlerteResponse;
import com.queenbee.api.alerte.dto.CreateAlerteRequest;
import com.queenbee.api.alerte.dto.NotificationResponse;
import com.queenbee.api.alerte.dto.SeuilResponse;
import com.queenbee.api.alerte.dto.SignalementRequest;
import com.queenbee.api.alerte.dto.UpdateAlerteRequest;
import com.queenbee.api.alerte.dto.UpsertSeuilRequest;
import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.TypeAlerte;
import com.queenbee.api.alerte.service.AlerteService;
import com.queenbee.api.alerte.service.NotificationService;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Alertes & Notifications", description = "Alert management, notifications, and threshold configuration")
public class AlerteController {

    private final AlerteService alerteService;
    private final NotificationService notificationService;

    public AlerteController(
            AlerteService alerteService,
            NotificationService notificationService) {
        this.alerteService = alerteService;
        this.notificationService = notificationService;
    }

    @GetMapping("/alertes")
    @Operation(summary = "List alerts within user's perimeter")
    public PageResponse<AlerteResponse> listAlertes(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(required = false) TypeAlerte type,
            @RequestParam(required = false) Gravite gravite,
            @RequestParam(required = false) Boolean ouverte,
            @RequestParam(required = false) UUID idRuche,
            @PageableDefault(size = 20, sort = "declencheeLe", direction = Sort.Direction.DESC) Pageable pageable) {
        return alerteService.listAlertes(
                user.id(),
                user.role(),
                type,
                gravite,
                ouverte,
                idRuche,
                pageable
        );
    }

    @PatchMapping("/alertes/{id}")
    @PreAuthorize("hasAnyRole('COORDINATEUR','GESTIONNAIRE','ADMINISTRATEUR')")
    @Operation(summary = "Acknowledge or close an alert")
    public AlerteResponse updateAlerte(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAlerteRequest request) {
        return alerteService.updateAlerte(
                id,
                user.id(),
                user.role(),
                request
        );
    }

    @PostMapping("/alertes/signalements")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Report a manual field alert (signalement)")
    public AlerteResponse createSignalement(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody SignalementRequest request) {
        return alerteService.createSignalement(
                user.id(),
                user.role(),
                request
        );
    }

    @PostMapping("/alertes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('COORDINATEUR','GESTIONNAIRE','ADMINISTRATEUR')")
    @Operation(summary = "Create an alert manually or from supervision/AI")
    public AlerteResponse createAlerte(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CreateAlerteRequest request) {
        return alerteService.createAlerte(
                user.id(),
                user.role(),
                request
        );
    }

    @GetMapping("/notifications")
    @Operation(summary = "Get current user's notifications")
    public PageResponse<NotificationResponse> getNotifications(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "false") boolean unreadOnly,
            @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.getUserNotifications(user.id(), unreadOnly, pageable);
    }

    @PatchMapping("/notifications/{id}/lue")
    @Operation(summary = "Mark a notification as read")
    public NotificationResponse markAsRead(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        return notificationService.markAsRead(id, user.id());
    }

    @GetMapping("/admin/seuils")
    @PreAuthorize("hasAnyRole('COORDINATEUR','GESTIONNAIRE','ADMINISTRATEUR')")
    @Operation(summary = "List alert thresholds")
    public List<SeuilResponse> getSeuils(@RequestParam(required = false) UUID siteId) {
        return alerteService.getSeuils(siteId);
    }

    @PutMapping("/admin/seuils")
    @PreAuthorize("hasAnyRole('GESTIONNAIRE','ADMINISTRATEUR')")
    @Operation(summary = "Create or update an alert threshold")
    public SeuilResponse upsertSeuil(@Valid @RequestBody UpsertSeuilRequest request) {
        return alerteService.upsertSeuil(request);
    }
}
