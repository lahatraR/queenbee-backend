package com.queenbee.api.rapport.controller;

import com.queenbee.api.rapport.dto.CreateRapportRequest;
import com.queenbee.api.rapport.dto.RapportResponse;
import com.queenbee.api.rapport.dto.SendRapportRequest;
import com.queenbee.api.rapport.service.RapportService;
import com.queenbee.api.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Impact reports are produced by the manager (CDC UC-G02); the administrator
 * keeps access for support.
 */
@RestController
@RequestMapping("/api/v1/rapports")
@PreAuthorize("hasAnyRole('GESTIONNAIRE','ADMINISTRATEUR')")
@Tag(name = "Rapports d'Impact", description = "Impact report generation, PDF download, and email dispatch")
public class RapportController {

    private final RapportService rapportService;

    public RapportController(RapportService rapportService) {
        this.rapportService = rapportService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generate an impact report")
    public RapportResponse createRapport(@AuthenticationPrincipal AuthenticatedUser user, @Valid @RequestBody CreateRapportRequest request) {
        return rapportService.createRapport(
                user.id(),
                user.role(),
                request
        );
    }

    @GetMapping(value = "/{id}/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @Operation(summary = "Download impact report as PDF")
    public ResponseEntity<byte[]> downloadPdf(@AuthenticationPrincipal AuthenticatedUser user, @PathVariable UUID id) {
        byte[] pdf = rapportService.generatePdf(
                id,
                user.id(),
                user.role()
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"rapport-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/{id}/envoi")
    @Operation(summary = "Send impact report to recipients")
    public RapportResponse sendRapport(
            @AuthenticationPrincipal AuthenticatedUser user,
            @PathVariable UUID id,
            @Valid @RequestBody SendRapportRequest request) {
        return rapportService.sendRapport(
                id,
                user.id(),
                user.role(),
                request
        );
    }
}
