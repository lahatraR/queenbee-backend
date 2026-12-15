package com.queenbee.api.auth;

import com.queenbee.api.auth.dto.AuthDtos.AuthResponse;
import com.queenbee.api.auth.dto.AuthDtos.UserSummary;
import com.queenbee.api.auth.service.AccountLockedException;
import com.queenbee.api.auth.service.AuthService;
import com.queenbee.api.auth.service.AuthService.SessionResult;
import com.queenbee.api.common.GlobalExceptionHandler;
import com.queenbee.api.common.Role;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.queenbee.api.auth.controller.AuthController;
import com.queenbee.api.auth.entity.Plateforme;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AuthController controller = new AuthController(authService, 7L);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_webPlatform_setsHttpOnlyCookieAndReturnsTokens() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                false, null, "access-jwt", "refresh-opaque", 900L, deviceId,
                new UserSummary(userId, "api@queenbee.org", "Bee", "Keeper", Role.APICULTEUR, "fr"));
        when(authService.login(any())).thenReturn(new SessionResult(response, Plateforme.WEB));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"api@queenbee.org","password":"secret","platform":"WEB"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("qb_refresh_token=refresh-opaque")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")))
                .andExpect(jsonPath("$.accessToken").value("access-jwt"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andExpect(jsonPath("$.mfaRequired").value(false));
    }

    @Test
    void login_mobilePlatform_returnsRefreshTokenInBodyWithoutCookie() throws Exception {
        AuthResponse response = new AuthResponse(
                false, null, "access-jwt", "refresh-opaque", 900L, UUID.randomUUID(),
                new UserSummary(UUID.randomUUID(), "api@queenbee.org", "Bee", "Keeper", Role.APICULTEUR, "fr"));
        when(authService.login(any())).thenReturn(new SessionResult(response, Plateforme.ANDROID));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"api@queenbee.org","password":"secret","platform":"ANDROID"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE))
                .andExpect(jsonPath("$.refreshToken").value("refresh-opaque"));
    }

    @Test
    void login_lockedAccount_returns423WithUnlockTime() throws Exception {
        Instant lockedUntil = Instant.parse("2026-12-15T10:15:00Z");
        when(authService.login(any())).thenThrow(new AccountLockedException(lockedUntil));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"api@queenbee.org","password":"secret"}
                                """))
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/account-locked"))
                .andExpect(jsonPath("$.lockedUntil").exists());
    }

    @Test
    void login_disabledAccount_returns403() throws Exception {
        when(authService.login(any())).thenThrow(new DisabledException("Account is disabled"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"api@queenbee.org","password":"secret"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/account-disabled"));
    }

    @Test
    void login_invalidCredentials_returns401ProblemDetail() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException("Invalid email or password"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"api@queenbee.org","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"));
    }

    @Test
    void verifyMfa_validRequest_returns200() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponse response = new AuthResponse(
                false, null, "mfa-access-jwt", "mfa-refresh", 900L, UUID.randomUUID(),
                new UserSummary(userId, "coord@queenbee.org", "Coord", "User", Role.COORDINATEUR, "fr"));
        when(authService.verifyMfa(any())).thenReturn(new SessionResult(response, Plateforme.WEB));

        mockMvc.perform(post("/api/v1/auth/mfa/verifier")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mfaToken":"challenge-jwt","code":"123456","platform":"WEB"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("qb_refresh_token=mfa-refresh")))
                .andExpect(jsonPath("$.accessToken").value("mfa-access-jwt"))
                .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void refresh_fromCookie_rotatesCookieAndReturnsNewToken() throws Exception {
        AuthResponse response = new AuthResponse(
                false, null, "new-access", "new-refresh", 900L, UUID.randomUUID(),
                new UserSummary(UUID.randomUUID(), "api@queenbee.org", "Bee", "Keeper", Role.APICULTEUR, "fr"));
        when(authService.refresh("cookie-refresh")).thenReturn(new SessionResult(response, Plateforme.WEB));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie(AuthController.REFRESH_COOKIE_NAME, "cookie-refresh")))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("qb_refresh_token=new-refresh")))
                .andExpect(jsonPath("$.accessToken").value("new-access"));
    }

    @Test
    void logout_clearsCookieAndReturns204() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout")
                        .cookie(new Cookie(AuthController.REFRESH_COOKIE_NAME, "cookie-refresh")))
                .andExpect(status().isNoContent())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));

        verify(authService).logout("cookie-refresh");
    }
}
