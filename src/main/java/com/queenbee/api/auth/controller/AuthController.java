package com.queenbee.api.auth.controller;

import com.queenbee.api.auth.dto.AuthDtos.AuthResponse;
import com.queenbee.api.auth.dto.AuthDtos.LoginRequest;
import com.queenbee.api.auth.dto.AuthDtos.LogoutRequest;
import com.queenbee.api.auth.dto.AuthDtos.MfaVerifyRequest;
import com.queenbee.api.auth.dto.AuthDtos.RefreshRequest;
import com.queenbee.api.auth.service.AuthService;
import com.queenbee.api.auth.service.AuthService.SessionResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import com.queenbee.api.auth.entity.Plateforme;

/**
 * REST controller for authentication, MFA verification, token refresh, and logout.
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentication", description = "Login, MFA verification, refresh token rotation, and logout")
public class AuthController {

    public static final String REFRESH_COOKIE_NAME = "qb_refresh_token";
    private static final String AUTH_COOKIE_PATH = "/api/v1/auth";

    private final AuthService authService;
    private final long refreshDaysWeb;

    public AuthController(
            AuthService authService,
            @Value("${queenbee.jwt.refresh-expiration-days-web:7}") long refreshDaysWeb
    ) {
        this.authService = authService;
        this.refreshDaysWeb = refreshDaysWeb;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate with email and password")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        SessionResult result = authService.login(request);
        return buildSessionResponse(result);
    }

    @PostMapping("/mfa/verifier")
    @Operation(summary = "Verify TOTP code to complete MFA login")
    public ResponseEntity<AuthResponse> verifyMfa(@Valid @RequestBody MfaVerifyRequest request) {
        SessionResult result = authService.verifyMfa(request);
        return buildSessionResponse(result);
    }

    @PostMapping("/refresh")
    @Operation(summary = "Rotate refresh token and issue a new access JWT")
    public ResponseEntity<AuthResponse> refresh(
            @RequestBody(required = false) RefreshRequest body,
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String cookieRefreshToken
    ) {
        String rawToken = resolveRefreshToken(body != null ? body.refreshToken() : null, cookieRefreshToken);
        SessionResult result = authService.refresh(rawToken);
        return buildSessionResponse(result);
    }

    @PostMapping("/logout")
    @Operation(summary = "Revoke current device session and clear refresh cookie")
    public ResponseEntity<Void> logout(
            @RequestBody(required = false) LogoutRequest body,
            @CookieValue(name = REFRESH_COOKIE_NAME, required = false) String cookieRefreshToken
    ) {
        String rawToken = resolveRefreshToken(body != null ? body.refreshToken() : null, cookieRefreshToken);
        authService.logout(rawToken);

        ResponseCookie clearedCookie = buildRefreshCookie("", Duration.ZERO);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }

    private ResponseEntity<AuthResponse> buildSessionResponse(SessionResult result) {
        AuthResponse response = result.response();
        ResponseEntity.BodyBuilder builder = ResponseEntity.ok();
        if (!response.mfaRequired()
                && result.platform() == Plateforme.WEB
                && response.refreshToken() != null) {
            ResponseCookie cookie = buildRefreshCookie(response.refreshToken(), Duration.ofDays(refreshDaysWeb));
            // Keep the token out of the JSON body: page scripts must never be able to read it.
            return builder.header(HttpHeaders.SET_COOKIE, cookie.toString()).body(response.withoutRefreshToken());
        }
        return builder.body(response);
    }

    private static ResponseCookie buildRefreshCookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE_NAME, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path(AUTH_COOKIE_PATH)
                .maxAge(maxAge)
                .build();
    }

    private static String resolveRefreshToken(String bodyToken, String cookieToken) {
        if (bodyToken != null && !bodyToken.isBlank()) {
            return bodyToken;
        }
        return cookieToken;
    }
}
