package com.queenbee.api.admin.controller;

import com.queenbee.api.admin.dto.AuditEntryResponse;
import com.queenbee.api.admin.dto.CreateUserRequest;
import com.queenbee.api.admin.dto.InfrastructureResponse;
import com.queenbee.api.admin.dto.UpdateUserRequest;
import com.queenbee.api.admin.dto.UpdateUserSitesRequest;
import com.queenbee.api.admin.dto.UpdateUserStatusRequest;
import com.queenbee.api.admin.dto.UserAdminResponse;
import com.queenbee.api.admin.service.AdminService;
import com.queenbee.api.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMINISTRATEUR')")
@Tag(name = "Administration", description = "User management, audit logs, and infrastructure monitoring")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/utilisateurs")
    @Operation(summary = "List all users")
    public List<UserAdminResponse> listUsers() {
        return adminService.listUsers();
    }

    @PostMapping("/utilisateurs")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a new user")
    public UserAdminResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return adminService.createUser(request);
    }

    @PutMapping("/utilisateurs/{id}")
    @Operation(summary = "Update user profile/role")
    public UserAdminResponse updateUser(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserRequest request) {
        return adminService.updateUser(id, request);
    }

    @PatchMapping("/utilisateurs/{id}/statut")
    @Operation(summary = "Activate or deactivate a user account")
    public UserAdminResponse updateUserStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserStatusRequest request) {
        return adminService.updateUserStatus(id, request);
    }

    @PutMapping("/utilisateurs/{id}/sites")
    @Operation(summary = "Assign a site to a coordinator")
    public UserAdminResponse updateCoordinatorSite(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateUserSitesRequest request) {
        return adminService.updateCoordinatorSite(id, request);
    }

    @GetMapping("/audit")
    @Operation(summary = "Query audit logs (paginated JSON or CSV export via format=csv)")
    public ResponseEntity<?> getAuditLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) UUID idUtilisateur,
            @RequestParam(defaultValue = "json") String format,
            @PageableDefault(size = 50, sort = "horodatageAudit", direction = Sort.Direction.DESC) Pageable pageable) {
        if ("csv".equalsIgnoreCase(format)) {
            String csv = adminService.exportAuditCsv(action, idUtilisateur);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"journal_audit.csv\"")
                    .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                    .body(csv);
        }
        PageResponse<AuditEntryResponse> page = adminService.getAuditLogs(action, idUtilisateur, pageable);
        return ResponseEntity.ok(page);
    }

    @GetMapping("/infrastructure")
    @Operation(summary = "Get environments, services, recent deployments, and open incidents")
    public InfrastructureResponse getInfrastructure() {
        return adminService.getInfrastructure();
    }
}
