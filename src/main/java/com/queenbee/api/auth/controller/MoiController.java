package com.queenbee.api.auth.controller;

import com.queenbee.api.auth.dto.ActivityResponse;
import com.queenbee.api.auth.dto.AuthDtos.ChangePasswordRequest;
import com.queenbee.api.auth.dto.AuthDtos.DeviceResponse;
import com.queenbee.api.auth.dto.AuthDtos.RegisterDeviceRequest;
import com.queenbee.api.auth.dto.AuthDtos.UpdateProfileRequest;
import com.queenbee.api.auth.dto.AuthDtos.UserProfileResponse;
import com.queenbee.api.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.queenbee.api.auth.service.ActivityService;
import com.queenbee.api.auth.service.AuthService;
import com.queenbee.api.common.PageResponse;

/**
 * REST controller for the authenticated user's own profile and registered devices.
 */
@RestController
@RequestMapping("/api/v1/moi")
@Tag(name = "Current User", description = "Authenticated user profile and device registration")
public class MoiController {

    private final AuthService authService;
    private final ActivityService activityService;

    public MoiController(AuthService authService, ActivityService activityService) {
        this.authService = authService;
        this.activityService = activityService;
    }

    @GetMapping
    @Operation(summary = "Get current user profile and accessible site IDs")
    public ResponseEntity<UserProfileResponse> getProfile(@AuthenticationPrincipal AuthenticatedUser user) {
        return ResponseEntity.ok(authService.getProfile(user.id()));
    }

    @PutMapping
    @Operation(summary = "Update current user profile")
    public ResponseEntity<UserProfileResponse> updateProfile(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        return ResponseEntity.ok(authService.updateProfile(user.id(), request));
    }

    @GetMapping("/historique")
    @Operation(summary = "List the current user's own activity, newest first (logins, profile changes…)")
    public PageResponse<ActivityResponse> getHistory(
            @AuthenticationPrincipal AuthenticatedUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return activityService.history(user.id(), page, size);
    }

    @PutMapping("/mot-de-passe")
    @Operation(
            summary = "Change the current user's password",
            description = "Requires the current password. Every session of the user is then closed, "
                    + "so they sign in again with the new password. A wrong current password counts "
                    + "toward the five-failure lock (400 INVALID_CURRENT_PASSWORD, then 423).")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        authService.changePassword(user.id(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/appareils")
    @Operation(summary = "Register or update a device and its push notification token")
    public ResponseEntity<DeviceResponse> registerDevice(
            @AuthenticationPrincipal AuthenticatedUser user,
            @Valid @RequestBody RegisterDeviceRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.registerDevice(user.id(), request));
    }
}
