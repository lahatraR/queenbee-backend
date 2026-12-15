package com.queenbee.api.auth.service;

import com.queenbee.api.auth.dto.AuthDtos.AuthResponse;
import com.queenbee.api.auth.dto.AuthDtos.ChangePasswordRequest;
import com.queenbee.api.auth.dto.AuthDtos.DeviceResponse;
import com.queenbee.api.auth.dto.AuthDtos.LoginRequest;
import com.queenbee.api.auth.dto.AuthDtos.MfaVerifyRequest;
import com.queenbee.api.auth.dto.AuthDtos.RegisterDeviceRequest;
import com.queenbee.api.auth.dto.AuthDtos.UpdateProfileRequest;
import com.queenbee.api.auth.dto.AuthDtos.UserProfileResponse;
import com.queenbee.api.auth.dto.AuthDtos.UserSummary;
import com.queenbee.api.common.BusinessException;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.ResourceNotFoundException;
import com.queenbee.api.security.AuthenticatedUser;
import com.queenbee.api.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import com.queenbee.api.auth.entity.Appareil;
import com.queenbee.api.auth.entity.Plateforme;
import com.queenbee.api.auth.entity.Utilisateur;
import com.queenbee.api.auth.repository.AppareilRepository;
import com.queenbee.api.auth.repository.UtilisateurRepository;

/**
 * Handles authentication, TOTP MFA verification, refresh token rotation, and user profile/device management.
 */
@Service
public class AuthService {

    public static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    /** Bcrypt ignores anything past 72 bytes; Spring Security refuses such passwords outright. */
    private static final int MAX_PASSWORD_BYTES = 72;

    private final UtilisateurRepository utilisateurRepository;
    private final AppareilRepository appareilRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TotpService totpService;
    private final PerimetreService perimetreService;
    private final long refreshDaysMobile;
    private final long refreshDaysWeb;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UtilisateurRepository utilisateurRepository,
            AppareilRepository appareilRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            TotpService totpService,
            PerimetreService perimetreService,
            @Value("${queenbee.jwt.refresh-expiration-days-mobile:30}") long refreshDaysMobile,
            @Value("${queenbee.jwt.refresh-expiration-days-web:7}") long refreshDaysWeb
    ) {
        this.utilisateurRepository = utilisateurRepository;
        this.appareilRepository = appareilRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.totpService = totpService;
        this.perimetreService = perimetreService;
        this.refreshDaysMobile = refreshDaysMobile;
        this.refreshDaysWeb = refreshDaysWeb;
    }

    public record SessionResult(AuthResponse response, Plateforme platform) {
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public SessionResult login(LoginRequest request) {
        Instant now = Instant.now();
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Utilisateur user = utilisateurRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        assertAccountActiveAndUnlocked(user, now);

        if (!passwordEncoder.matches(request.password(), user.getMotDePasseHash())) {
            throw failedAttempt(user, now, "Invalid email or password");
        }

        if (user.getRole().requiresMfa()) {
            // The counter is reset only once the MFA code is accepted: resetting it here
            // would let anyone with the password retry MFA codes without limit.
            String mfaToken = jwtService.generateMfaChallengeToken(
                    user.getIdUtilisateur(), user.getRole(), user.getEmail());
            AuthResponse response = new AuthResponse(
                    true, mfaToken, null, null, 0L, null, toSummary(user));
            return new SessionResult(response, resolvePlatform(request.platform()));
        }

        resetFailedAttempts(user);
        return openAuthenticatedSession(
                user, false, request.deviceId(), request.platform(), request.appVersion(), request.pushToken(), now);
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public SessionResult verifyMfa(MfaVerifyRequest request) {
        Instant now = Instant.now();
        AuthenticatedUser principal;
        try {
            principal = jwtService.extractUser(request.mfaToken());
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BadCredentialsException("Invalid or expired MFA token");
        }

        Utilisateur user = utilisateurRepository.findById(principal.id())
                .orElseThrow(() -> new BadCredentialsException("Invalid MFA token"));

        assertAccountActiveAndUnlocked(user, now);

        if (user.getMfaActiveeLe() == null || user.getMfaSecretChiffre() == null) {
            throw new BadCredentialsException("MFA is not configured for this account");
        }
        if (!totpService.verifyCode(user.getMfaSecretChiffre(), request.code(), now)) {
            throw failedAttempt(user, now, "Invalid MFA code");
        }

        resetFailedAttempts(user);
        return openAuthenticatedSession(
                user, true, request.deviceId(), request.platform(), request.appVersion(), request.pushToken(), now);
    }

    @Transactional
    public SessionResult refresh(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is required");
        }
        Instant now = Instant.now();
        String hash = sha256Hex(rawRefreshToken);
        Appareil appareil = appareilRepository.findByRefreshTokenHashAndSessionRevoqueeLeIsNull(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid or revoked refresh token"));

        if (appareil.getSessionExpireLe() == null || !appareil.getSessionExpireLe().isAfter(now)) {
            throw new BadCredentialsException("Refresh token expired");
        }

        Utilisateur user = utilisateurRepository.findById(appareil.getIdUtilisateur())
                .orElseThrow(() -> new BadCredentialsException("User not found"));
        assertAccountActiveAndUnlocked(user, now);

        String newRawRefresh = generateOpaqueToken();
        appareil.setRefreshTokenHash(sha256Hex(newRawRefresh));
        appareil.setSessionOuverteLe(now);
        appareil.setSessionExpireLe(now.plus(refreshDaysFor(appareil.getPlateforme()), ChronoUnit.DAYS));
        appareilRepository.save(appareil);

        // A privileged user only holds a refresh token after passing MFA at login.
        boolean mfaVerified = user.getRole().requiresMfa();
        String accessToken = jwtService.generateAccessToken(
                user.getIdUtilisateur(), user.getRole(), user.getEmail(), mfaVerified);
        AuthResponse response = new AuthResponse(
                false, null, accessToken, newRawRefresh, jwtService.getAccessExpirationSeconds(),
                appareil.getIdAppareil(), toSummary(user));
        return new SessionResult(response, appareil.getPlateforme());
    }

    @Transactional
    public void logout(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            return;
        }
        String hash = sha256Hex(rawRefreshToken);
        appareilRepository.findByRefreshTokenHashAndSessionRevoqueeLeIsNull(hash)
                .ifPresent(appareil -> revokeSession(appareil, Instant.now()));
    }

    /**
     * Changes the password once the current one is confirmed, then closes every session of
     * the user, this one included: a stolen session cannot outlive the new password.
     * A wrong current password counts as a failed attempt, like at login; the attempt that
     * locks the account also closes the sessions, so whoever holds one cannot keep guessing.
     */
    @Transactional(noRollbackFor = {AuthenticationException.class, BusinessException.class})
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        Instant now = Instant.now();
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        assertAccountActiveAndUnlocked(user, now);

        if (!passwordEncoder.matches(request.motDePasseActuel(), user.getMotDePasseHash())) {
            AuthenticationException failure = failedAttempt(user, now, "Current password is incorrect");
            if (failure instanceof AccountLockedException locked) {
                revokeAllSessions(userId, now);
                throw locked;
            }
            throw new BusinessException(
                    "Current password is incorrect", HttpStatus.BAD_REQUEST, "INVALID_CURRENT_PASSWORD");
        }
        if (request.nouveauMotDePasse().getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new BusinessException(
                    "New password is longer than " + MAX_PASSWORD_BYTES + " bytes",
                    HttpStatus.BAD_REQUEST, "PASSWORD_TOO_LONG");
        }
        if (passwordEncoder.matches(request.nouveauMotDePasse(), user.getMotDePasseHash())) {
            throw new BusinessException(
                    "New password must differ from the current one", HttpStatus.BAD_REQUEST, "SAME_PASSWORD");
        }

        user.setMotDePasseHash(passwordEncoder.encode(request.nouveauMotDePasse()));
        user.setTentativesEchouees(0);
        user.setBloqueJusquA(null);
        utilisateurRepository.save(user);
        revokeAllSessions(userId, now);
    }

    private void revokeAllSessions(UUID userId, Instant now) {
        appareilRepository.findByIdUtilisateurAndSessionRevoqueeLeIsNull(userId)
                .forEach(appareil -> revokeSession(appareil, now));
    }

    private void revokeSession(Appareil appareil, Instant now) {
        appareil.setSessionRevoqueeLe(now);
        appareil.setRefreshTokenHash(null);
        appareil.setSessionOuverteLe(null);
        appareil.setSessionExpireLe(null);
        appareilRepository.save(appareil);
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getProfile(UUID userId) {
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        return toProfileResponse(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        Utilisateur user = utilisateurRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur", userId));
        user.setNom(request.nom().trim());
        user.setPrenom(request.prenom().trim());
        user.setTelephone(request.telephone() != null ? request.telephone().trim() : null);
        user.setLangue(request.langue().trim());
        utilisateurRepository.save(user);
        return toProfileResponse(user);
    }

    @Transactional
    public DeviceResponse registerDevice(UUID userId, RegisterDeviceRequest request) {
        Appareil appareil;
        if (request.idAppareil() != null) {
            appareil = appareilRepository.findById(request.idAppareil())
                    .orElseThrow(() -> new ResourceNotFoundException("Appareil", request.idAppareil()));
            if (!appareil.getIdUtilisateur().equals(userId)) {
                throw new AccessDeniedException("Device does not belong to current user");
            }
        } else {
            appareil = new Appareil();
            appareil.setIdUtilisateur(userId);
        }
        appareil.setPlateforme(request.plateforme());
        appareil.setVersionApp(request.versionApp());
        appareil.setJetonPush(request.jetonPush());
        Appareil saved = appareilRepository.save(appareil);
        return new DeviceResponse(
                saved.getIdAppareil(),
                saved.getPlateforme(),
                saved.getVersionApp(),
                saved.getEnregistreLe()
        );
    }

    private SessionResult openAuthenticatedSession(
            Utilisateur user,
            boolean mfaVerified,
            UUID deviceId,
            Plateforme requestedPlatform,
            String appVersion,
            String pushToken,
            Instant now
    ) {
        Plateforme platform = resolvePlatform(requestedPlatform);
        Appareil appareil = resolveOrCreateDevice(user.getIdUtilisateur(), deviceId, platform);
        appareil.setPlateforme(platform);
        if (appVersion != null) {
            appareil.setVersionApp(appVersion);
        }
        if (pushToken != null) {
            appareil.setJetonPush(pushToken);
        }

        String rawRefreshToken = generateOpaqueToken();
        appareil.setRefreshTokenHash(sha256Hex(rawRefreshToken));
        appareil.setSessionOuverteLe(now);
        appareil.setSessionExpireLe(now.plus(refreshDaysFor(platform), ChronoUnit.DAYS));
        appareil.setSessionRevoqueeLe(null);
        Appareil savedDevice = appareilRepository.save(appareil);

        String accessToken = jwtService.generateAccessToken(
                user.getIdUtilisateur(), user.getRole(), user.getEmail(), mfaVerified);
        AuthResponse response = new AuthResponse(
                false, null, accessToken, rawRefreshToken, jwtService.getAccessExpirationSeconds(),
                savedDevice.getIdAppareil(), toSummary(user));
        return new SessionResult(response, platform);
    }

    private Appareil resolveOrCreateDevice(UUID userId, UUID deviceId, Plateforme platform) {
        if (deviceId != null) {
            return appareilRepository.findById(deviceId)
                    .filter(existing -> existing.getIdUtilisateur().equals(userId))
                    .orElseGet(() -> newDevice(userId, platform));
        }
        return newDevice(userId, platform);
    }

    private static Appareil newDevice(UUID userId, Plateforme platform) {
        Appareil appareil = new Appareil();
        appareil.setIdUtilisateur(userId);
        appareil.setPlateforme(platform);
        return appareil;
    }

    /**
     * Counts a wrong password or MFA code. Failures of both factors add up, and the
     * {@value #MAX_FAILED_ATTEMPTS}th in a row locks the account for {@link #LOCK_DURATION}.
     * Returns the error to throw: the attempt that triggers the lock already reports it.
     */
    private AuthenticationException failedAttempt(Utilisateur user, Instant now, String message) {
        int attempts = user.getTentativesEchouees() + 1;
        user.setTentativesEchouees(attempts);
        if (attempts < MAX_FAILED_ATTEMPTS) {
            utilisateurRepository.save(user);
            return new BadCredentialsException(message);
        }
        user.setBloqueJusquA(now.plus(LOCK_DURATION));
        utilisateurRepository.save(user);
        return new AccountLockedException(user.getBloqueJusquA());
    }

    /** Clears the failure counter once the user is fully authenticated. */
    private void resetFailedAttempts(Utilisateur user) {
        if (user.getTentativesEchouees() > 0 || user.getBloqueJusquA() != null) {
            user.setTentativesEchouees(0);
            user.setBloqueJusquA(null);
            utilisateurRepository.save(user);
        }
    }

    private static void assertAccountActiveAndUnlocked(Utilisateur user, Instant now) {
        if (user.getDesactiveLe() != null) {
            throw new DisabledException("Account is disabled");
        }
        if (user.getBloqueJusquA() != null && user.getBloqueJusquA().isAfter(now)) {
            throw new AccountLockedException(user.getBloqueJusquA());
        }
    }

    private long refreshDaysFor(Plateforme platform) {
        return platform == Plateforme.WEB ? refreshDaysWeb : refreshDaysMobile;
    }

    private static Plateforme resolvePlatform(Plateforme platform) {
        return platform != null ? platform : Plateforme.WEB;
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private UserProfileResponse toProfileResponse(Utilisateur user) {
        return new UserProfileResponse(
                user.getIdUtilisateur(),
                user.getEmail(),
                user.getTelephone(),
                user.getNom(),
                user.getPrenom(),
                user.getLangue(),
                user.getRole(),
                user.getMfaActiveeLe() != null,
                user.getCompteCreeLe(),
                perimetreService.getAccessibleSiteIds(user.getIdUtilisateur(), user.getRole())
        );
    }

    private static UserSummary toSummary(Utilisateur user) {
        return new UserSummary(
                user.getIdUtilisateur(),
                user.getEmail(),
                user.getNom(),
                user.getPrenom(),
                user.getRole(),
                user.getLangue()
        );
    }
}
