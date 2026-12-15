package com.queenbee.api.auth;

import com.queenbee.api.auth.dto.AuthDtos.ChangePasswordRequest;
import com.queenbee.api.auth.dto.AuthDtos.DeviceResponse;
import com.queenbee.api.auth.dto.AuthDtos.LoginRequest;
import com.queenbee.api.auth.dto.AuthDtos.MfaVerifyRequest;
import com.queenbee.api.auth.dto.AuthDtos.RegisterDeviceRequest;
import com.queenbee.api.auth.dto.AuthDtos.UpdateProfileRequest;
import com.queenbee.api.auth.dto.AuthDtos.UserProfileResponse;
import com.queenbee.api.auth.service.AuthService;
import com.queenbee.api.auth.service.AuthService.SessionResult;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import com.queenbee.api.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import com.queenbee.api.auth.service.AccountLockedException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import com.queenbee.api.auth.entity.Appareil;
import com.queenbee.api.auth.entity.Plateforme;
import com.queenbee.api.auth.entity.Utilisateur;
import com.queenbee.api.auth.repository.AppareilRepository;
import com.queenbee.api.auth.repository.UtilisateurRepository;
import com.queenbee.api.auth.service.TotpService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;

    @Mock
    private AppareilRepository appareilRepository;

    @Mock
    private PerimetreService perimetreService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private TotpService totpService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService("queenbee-test-secret-key-at-least-32-bytes-long", 900);
        totpService = new TotpService("queenbee-test-mfa-encryption-key-32-bytes");
        authService = new AuthService(
                utilisateurRepository,
                appareilRepository,
                passwordEncoder,
                jwtService,
                totpService,
                perimetreService,
                30L,
                7L
        );
    }

    @Test
    void login_apiculteurSuccess_issuesAccessAndRefreshTokens() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        user.setTentativesEchouees(2);
        when(utilisateurRepository.findByEmailIgnoreCase("api@queenbee.org")).thenReturn(Optional.of(user));
        when(appareilRepository.save(any(Appareil.class))).thenAnswer(inv -> {
            Appareil a = inv.getArgument(0);
            if (a.getIdAppareil() == null) {
                a.setIdAppareil(UUID.randomUUID());
            }
            return a;
        });

        SessionResult result = authService.login(new LoginRequest(
                "API@queenbee.org", "secret123", null, Plateforme.ANDROID, "1.0.0", "fcm-1"));

        assertFalse(result.response().mfaRequired());
        assertNotNull(result.response().accessToken());
        assertNotNull(result.response().refreshToken());
        assertEquals(Plateforme.ANDROID, result.platform());
        assertEquals(0, user.getTentativesEchouees());
        assertNull(user.getBloqueJusquA());
    }

    @Test
    void login_coordinateurSuccess_requiresMfaChallenge() {
        Utilisateur user = buildUser(Role.COORDINATEUR, "secret123");
        when(utilisateurRepository.findByEmailIgnoreCase("coord@queenbee.org")).thenReturn(Optional.of(user));

        SessionResult result = authService.login(new LoginRequest(
                "coord@queenbee.org", "secret123", null, Plateforme.WEB, null, null));

        assertTrue(result.response().mfaRequired());
        assertNotNull(result.response().mfaToken());
        assertNull(result.response().accessToken());
        assertNull(result.response().refreshToken());
    }

    @Test
    void login_fifthFailedAttempt_locksAccount() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        user.setTentativesEchouees(4);
        when(utilisateurRepository.findByEmailIgnoreCase("api@queenbee.org")).thenReturn(Optional.of(user));

        AccountLockedException locked = assertThrows(AccountLockedException.class, () -> authService.login(
                new LoginRequest("api@queenbee.org", "wrong-pass", null, Plateforme.WEB, null, null)));

        assertEquals(5, user.getTentativesEchouees());
        assertNotNull(user.getBloqueJusquA());
        assertEquals(user.getBloqueJusquA(), locked.getLockedUntil());
        verify(utilisateurRepository).save(user);
    }

    @Test
    void login_lockedOrDisabledAccount_throwsException() {
        Utilisateur locked = buildUser(Role.APICULTEUR, "secret123");
        locked.setBloqueJusquA(Instant.now().plusSeconds(300));
        when(utilisateurRepository.findByEmailIgnoreCase("locked@queenbee.org")).thenReturn(Optional.of(locked));

        assertThrows(AccountLockedException.class, () -> authService.login(
                new LoginRequest("locked@queenbee.org", "secret123", null, Plateforme.WEB, null, null)));

        Utilisateur disabled = buildUser(Role.APICULTEUR, "secret123");
        disabled.setDesactiveLe(Instant.now().minusSeconds(60));
        when(utilisateurRepository.findByEmailIgnoreCase("disabled@queenbee.org")).thenReturn(Optional.of(disabled));

        assertThrows(DisabledException.class, () -> authService.login(
                new LoginRequest("disabled@queenbee.org", "secret123", null, Plateforme.WEB, null, null)));
    }

    @Test
    void verifyMfa_validCode_issuesAuthenticatedSession() {
        String base32Secret = "JBSWY3DPEHPK3PXP";
        Utilisateur user = buildUser(Role.COORDINATEUR, "secret123");
        user.setMfaSecretChiffre(totpService.encryptSecret(base32Secret));
        user.setMfaActiveeLe(Instant.now().minusSeconds(3600));

        String mfaToken = jwtService.generateMfaChallengeToken(user.getIdUtilisateur(), Role.COORDINATEUR, user.getEmail());
        String code = totpService.generateCode(base32Secret, Instant.now());

        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(appareilRepository.save(any(Appareil.class))).thenAnswer(inv -> {
            Appareil a = inv.getArgument(0);
            a.setIdAppareil(UUID.randomUUID());
            return a;
        });

        SessionResult result = authService.verifyMfa(
                new MfaVerifyRequest(mfaToken, code, null, Plateforme.WEB, null, null));

        assertFalse(result.response().mfaRequired());
        assertNotNull(result.response().accessToken());
        assertNotNull(result.response().refreshToken());
        assertTrue(jwtService.extractUser(result.response().accessToken()).mfaVerified());
    }

    @Test
    void verifyMfa_invalidCode_throwsBadCredentials() {
        Utilisateur user = buildUser(Role.COORDINATEUR, "secret123");
        user.setMfaSecretChiffre(totpService.encryptSecret("JBSWY3DPEHPK3PXP"));
        user.setMfaActiveeLe(Instant.now().minusSeconds(3600));
        String mfaToken = jwtService.generateMfaChallengeToken(user.getIdUtilisateur(), Role.COORDINATEUR, user.getEmail());

        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class, () -> authService.verifyMfa(
                new MfaVerifyRequest(mfaToken, "000000", null, Plateforme.WEB, null, null)));
    }

    @Test
    void verifyMfa_invalidCode_countsFailedAttempt() {
        Utilisateur user = buildMfaUser();
        user.setTentativesEchouees(1);
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        assertThrows(BadCredentialsException.class, () -> authService.verifyMfa(
                new MfaVerifyRequest(mfaTokenFor(user), wrongCode(), null, Plateforme.WEB, null, null)));

        assertEquals(2, user.getTentativesEchouees());
        assertNull(user.getBloqueJusquA());
        verify(utilisateurRepository).save(user);
    }

    @Test
    void verifyMfa_fifthInvalidCode_locksAccount() {
        Utilisateur user = buildMfaUser();
        user.setTentativesEchouees(4);
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        AccountLockedException locked = assertThrows(AccountLockedException.class, () -> authService.verifyMfa(
                new MfaVerifyRequest(mfaTokenFor(user), wrongCode(), null, Plateforme.WEB, null, null)));

        assertEquals(5, user.getTentativesEchouees());
        assertNotNull(user.getBloqueJusquA());
        assertEquals(user.getBloqueJusquA(), locked.getLockedUntil());
    }

    @Test
    void verifyMfa_validCode_resetsFailedAttempts() {
        Utilisateur user = buildMfaUser();
        user.setTentativesEchouees(3);
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(appareilRepository.save(any(Appareil.class))).thenAnswer(inv -> inv.getArgument(0));

        authService.verifyMfa(new MfaVerifyRequest(
                mfaTokenFor(user), totpService.generateCode(MFA_SECRET, Instant.now()), null, Plateforme.WEB, null, null));

        assertEquals(0, user.getTentativesEchouees());
    }

    @Test
    void login_privilegedUserWithCorrectPassword_keepsFailedAttemptsUntilMfaSucceeds() {
        Utilisateur user = buildUser(Role.COORDINATEUR, "secret123");
        user.setTentativesEchouees(3);
        when(utilisateurRepository.findByEmailIgnoreCase("coord@queenbee.org")).thenReturn(Optional.of(user));

        authService.login(new LoginRequest("coord@queenbee.org", "secret123", null, Plateforme.WEB, null, null));

        assertEquals(3, user.getTentativesEchouees());
    }

    @Test
    void refresh_rotatesTokenAndIssuesNewAccessToken() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        String oldRaw = "old-refresh-token-value";
        String oldHash = AuthService.sha256Hex(oldRaw);

        Appareil appareil = new Appareil();
        appareil.setIdAppareil(UUID.randomUUID());
        appareil.setIdUtilisateur(user.getIdUtilisateur());
        appareil.setPlateforme(Plateforme.WEB);
        appareil.setRefreshTokenHash(oldHash);
        appareil.setSessionExpireLe(Instant.now().plusSeconds(3600));

        when(appareilRepository.findByRefreshTokenHashAndSessionRevoqueeLeIsNull(oldHash))
                .thenReturn(Optional.of(appareil));
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(appareilRepository.save(any(Appareil.class))).thenAnswer(inv -> inv.getArgument(0));

        SessionResult result = authService.refresh(oldRaw);

        assertNotNull(result.response().accessToken());
        assertNotNull(result.response().refreshToken());
        assertNotEquals(oldRaw, result.response().refreshToken());
        assertNotEquals(oldHash, appareil.getRefreshTokenHash());
    }

    @Test
    void logout_revokesDeviceSession() {
        String raw = "active-refresh-token";
        String hash = AuthService.sha256Hex(raw);
        Appareil appareil = new Appareil();
        appareil.setIdAppareil(UUID.randomUUID());
        appareil.setRefreshTokenHash(hash);

        when(appareilRepository.findByRefreshTokenHashAndSessionRevoqueeLeIsNull(hash))
                .thenReturn(Optional.of(appareil));

        authService.logout(raw);

        assertNotNull(appareil.getSessionRevoqueeLe());
        assertNull(appareil.getRefreshTokenHash());
        verify(appareilRepository).save(appareil);
    }

    @Test
    void getProfileAndUpdateAndRegisterDevice_workAndEnforceOwnership() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        UUID siteId = UUID.randomUUID();
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(perimetreService.getAccessibleSiteIds(user.getIdUtilisateur(), Role.APICULTEUR))
                .thenReturn(Set.of(siteId));

        UserProfileResponse profile = authService.getProfile(user.getIdUtilisateur());
        assertEquals(Set.of(siteId), profile.accessibleSiteIds());

        UserProfileResponse updated = authService.updateProfile(
                user.getIdUtilisateur(), new UpdateProfileRequest("Dupont", "Marie", "+33600000000", "en"));
        assertEquals("Dupont", updated.nom());
        assertEquals("en", updated.langue());

        UUID otherDeviceId = UUID.randomUUID();
        Appareil otherDevice = new Appareil();
        otherDevice.setIdAppareil(otherDeviceId);
        otherDevice.setIdUtilisateur(UUID.randomUUID());
        when(appareilRepository.findById(otherDeviceId)).thenReturn(Optional.of(otherDevice));

        assertThrows(AccessDeniedException.class, () -> authService.registerDevice(
                user.getIdUtilisateur(), new RegisterDeviceRequest(otherDeviceId, Plateforme.IOS, "1.1", "tok")));

        when(appareilRepository.save(any(Appareil.class))).thenAnswer(inv -> {
            Appareil a = inv.getArgument(0);
            a.setIdAppareil(UUID.randomUUID());
            return a;
        });
        DeviceResponse created = authService.registerDevice(
                user.getIdUtilisateur(), new RegisterDeviceRequest(null, Plateforme.ANDROID, "1.2.0", "fcm-tok"));
        assertEquals(Plateforme.ANDROID, created.plateforme());
    }

    private static final String MFA_SECRET = "JBSWY3DPEHPK3PXP";

    private Utilisateur buildMfaUser() {
        Utilisateur user = buildUser(Role.COORDINATEUR, "secret123");
        user.setMfaSecretChiffre(totpService.encryptSecret(MFA_SECRET));
        user.setMfaActiveeLe(Instant.now().minusSeconds(3600));
        return user;
    }

    private String mfaTokenFor(Utilisateur user) {
        return jwtService.generateMfaChallengeToken(user.getIdUtilisateur(), user.getRole(), user.getEmail());
    }

    /** A code that is not valid in the current TOTP window (previous, current or next step). */
    private String wrongCode() {
        Instant now = Instant.now();
        Set<String> valid = Set.of(
                totpService.generateCode(MFA_SECRET, now.minusSeconds(30)),
                totpService.generateCode(MFA_SECRET, now),
                totpService.generateCode(MFA_SECRET, now.plusSeconds(30)));
        for (int candidate = 0; ; candidate++) {
            String code = String.format("%06d", candidate);
            if (!valid.contains(code)) {
                return code;
            }
        }
    }

    @Test
    void changePassword_rightCurrentPassword_storesNewHashAndClosesEverySession() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        user.setTentativesEchouees(2);
        Appareil phone = activeSession(user);
        Appareil browser = activeSession(user);
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(appareilRepository.findByIdUtilisateurAndSessionRevoqueeLeIsNull(user.getIdUtilisateur()))
                .thenReturn(List.of(phone, browser));

        authService.changePassword(user.getIdUtilisateur(), new ChangePasswordRequest("secret123", "new-secret-456"));

        assertTrue(passwordEncoder.matches("new-secret-456", user.getMotDePasseHash()));
        assertEquals(0, user.getTentativesEchouees());
        for (Appareil session : List.of(phone, browser)) {
            assertNotNull(session.getSessionRevoqueeLe());
            assertNull(session.getRefreshTokenHash());
        }
    }

    @Test
    void changePassword_wrongCurrentPassword_countsFailedAttemptAndKeepsSessions() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        String oldHash = user.getMotDePasseHash();
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        BusinessException error = assertThrows(BusinessException.class, () -> authService.changePassword(
                user.getIdUtilisateur(), new ChangePasswordRequest("wrong-pass", "new-secret-456")));

        assertEquals("INVALID_CURRENT_PASSWORD", error.getErrorCode());
        assertEquals(400, error.getStatus().value());
        assertEquals(1, user.getTentativesEchouees());
        assertEquals(oldHash, user.getMotDePasseHash());
        verify(appareilRepository, never()).findByIdUtilisateurAndSessionRevoqueeLeIsNull(any());
    }

    @Test
    void changePassword_fifthWrongCurrentPassword_locksAccountAndClosesSessions() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        user.setTentativesEchouees(4);
        Appareil session = activeSession(user);
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));
        when(appareilRepository.findByIdUtilisateurAndSessionRevoqueeLeIsNull(user.getIdUtilisateur()))
                .thenReturn(List.of(session));

        AccountLockedException locked = assertThrows(AccountLockedException.class, () -> authService.changePassword(
                user.getIdUtilisateur(), new ChangePasswordRequest("wrong-pass", "new-secret-456")));

        assertEquals(user.getBloqueJusquA(), locked.getLockedUntil());
        assertNotNull(session.getSessionRevoqueeLe());
    }

    @Test
    void changePassword_lockedAccount_isRefusedBeforeCheckingThePassword() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        user.setBloqueJusquA(Instant.now().plusSeconds(600));
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        assertThrows(AccountLockedException.class, () -> authService.changePassword(
                user.getIdUtilisateur(), new ChangePasswordRequest("secret123", "new-secret-456")));
        assertTrue(passwordEncoder.matches("secret123", user.getMotDePasseHash()));
    }

    @Test
    void changePassword_sameOrTooLongNewPassword_isRefused() {
        Utilisateur user = buildUser(Role.APICULTEUR, "secret123");
        when(utilisateurRepository.findById(user.getIdUtilisateur())).thenReturn(Optional.of(user));

        BusinessException same = assertThrows(BusinessException.class, () -> authService.changePassword(
                user.getIdUtilisateur(), new ChangePasswordRequest("secret123", "secret123")));
        assertEquals("SAME_PASSWORD", same.getErrorCode());

        // 40 accented letters pass the 72-character limit but take 80 bytes.
        BusinessException tooLong = assertThrows(BusinessException.class, () -> authService.changePassword(
                user.getIdUtilisateur(), new ChangePasswordRequest("secret123", "é".repeat(40))));
        assertEquals("PASSWORD_TOO_LONG", tooLong.getErrorCode());
        assertEquals(0, user.getTentativesEchouees());
    }

    private static Appareil activeSession(Utilisateur user) {
        Appareil appareil = new Appareil();
        appareil.setIdAppareil(UUID.randomUUID());
        appareil.setIdUtilisateur(user.getIdUtilisateur());
        appareil.setRefreshTokenHash(AuthService.sha256Hex(UUID.randomUUID().toString()));
        appareil.setSessionExpireLe(Instant.now().plusSeconds(3600));
        return appareil;
    }

    private Utilisateur buildUser(Role role, String rawPassword) {
        Utilisateur user = new Utilisateur();
        user.setIdUtilisateur(UUID.randomUUID());
        user.setEmail(role == Role.APICULTEUR ? "api@queenbee.org" : "coord@queenbee.org");
        user.setMotDePasseHash(passwordEncoder.encode(rawPassword));
        user.setNom("Test");
        user.setPrenom("User");
        user.setLangue("fr");
        user.setRole(role);
        return user;
    }
}
