package com.queenbee.api.auth.dto;

import com.queenbee.api.common.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import com.queenbee.api.auth.entity.Plateforme;

/**
 * Request and response DTOs for authentication and user profile endpoints.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            UUID deviceId,
            Plateforme platform,
            @Size(max = 20) String appVersion,
            String pushToken
    ) {
    }

    public record MfaVerifyRequest(
            @NotBlank String mfaToken,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "TOTP code must be 6 digits") String code,
            UUID deviceId,
            Plateforme platform,
            @Size(max = 20) String appVersion,
            String pushToken
    ) {
    }

    public record RefreshRequest(
            String refreshToken
    ) {
    }

    public record LogoutRequest(
            String refreshToken
    ) {
    }

    public record AuthResponse(
            boolean mfaRequired,
            String mfaToken,
            String accessToken,
            String refreshToken,
            long expiresInSeconds,
            UUID deviceId,
            UserSummary user
    ) {
        /** Same response without the refresh token, which the web receives only as an HttpOnly cookie. */
        public AuthResponse withoutRefreshToken() {
            return new AuthResponse(mfaRequired, mfaToken, accessToken, null, expiresInSeconds, deviceId, user);
        }
    }

    public record UserSummary(
            UUID id,
            String email,
            String nom,
            String prenom,
            Role role,
            String langue
    ) {
    }

    public record UserProfileResponse(
            UUID id,
            String email,
            String telephone,
            String nom,
            String prenom,
            String langue,
            Role role,
            boolean mfaActive,
            Instant compteCreeLe,
            Set<UUID> accessibleSiteIds
    ) {
    }

    public record UpdateProfileRequest(
            @NotBlank @Size(max = 100) String nom,
            @NotBlank @Size(max = 100) String prenom,
            @Size(max = 30) String telephone,
            @NotBlank @Size(max = 5) String langue
    ) {
    }

    /**
     * Bcrypt reads at most 72 bytes, so longer passwords are refused rather than cut short.
     * The service also checks the length in bytes, for passwords with accented letters.
     */
    public record ChangePasswordRequest(
            @NotBlank String motDePasseActuel,
            @NotBlank @Size(min = 8, max = 72) String nouveauMotDePasse
    ) {
    }

    public record RegisterDeviceRequest(
            UUID idAppareil,
            @NotNull Plateforme plateforme,
            @Size(max = 20) String versionApp,
            String jetonPush
    ) {
    }

    public record DeviceResponse(
            UUID idAppareil,
            Plateforme plateforme,
            String versionApp,
            Instant enregistreLe
    ) {
    }
}
