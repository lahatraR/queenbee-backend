package com.queenbee.api.sync.controller;

import com.queenbee.api.common.PageResponse;
import com.queenbee.api.sync.dto.SyncDtos.ConflitSyncResponse;
import com.queenbee.api.sync.dto.SyncDtos.ResolveConflitRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPullResponse;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import com.queenbee.api.security.CurrentUser;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import com.queenbee.api.sync.entity.TypeObjetConflit;
import com.queenbee.api.sync.service.SyncService;

/**
 * REST controller for offline synchronization and conflict resolution.
 */
@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/push")
    public ResponseEntity<SyncPushResponse> push(
            Authentication authentication,
            @Valid @RequestBody SyncPushRequest request
    ) {
        return ResponseEntity.ok(syncService.push(
                CurrentUser.id(authentication),
                CurrentUser.role(authentication),
                request
        ));
    }

    @GetMapping("/pull")
    public ResponseEntity<SyncPullResponse> pull(
            Authentication authentication,
            @RequestParam(name = "curseur", required = false) Instant curseur,
            @RequestParam(name = "entites", required = false) List<TypeObjetConflit> entites
    ) {
        return ResponseEntity.ok(syncService.pull(
                CurrentUser.id(authentication),
                CurrentUser.role(authentication),
                curseur,
                entites
        ));
    }

    @GetMapping("/conflits")
    public ResponseEntity<PageResponse<ConflitSyncResponse>> listConflits(
            @RequestParam(name = "nonResolusSeulement", defaultValue = "true") boolean unresolvedOnly,
            @PageableDefault(size = 20) Pageable pageable
    ) {
        return ResponseEntity.ok(syncService.listConflits(unresolvedOnly, pageable));
    }

    @PostMapping("/conflits/{id}/resolution")
    public ResponseEntity<ConflitSyncResponse> resolveConflit(
            @PathVariable UUID id,
            @Valid @RequestBody ResolveConflitRequest request
    ) {
        return ResponseEntity.ok(syncService.resolveConflit(id, request));
    }
}
