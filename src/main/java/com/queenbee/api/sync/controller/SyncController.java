package com.queenbee.api.sync.controller;

import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.Role;
import com.queenbee.api.sync.dto.SyncDtos.ConflitSyncResponse;
import com.queenbee.api.sync.dto.SyncDtos.ResolveConflitRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPullResponse;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushRequest;
import com.queenbee.api.sync.dto.SyncDtos.SyncPushResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
                extractUserId(authentication),
                extractRole(authentication),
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
                extractUserId(authentication),
                extractRole(authentication),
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
