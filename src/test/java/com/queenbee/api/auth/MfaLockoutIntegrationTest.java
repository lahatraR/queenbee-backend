package com.queenbee.api.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.auth.service.TotpService;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Wrong MFA codes count toward the five-failure lock, and re-entering the
 * password does not reset the counter (CDC 8.2, MFA for privileged roles).
 */
class MfaLockoutIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "Lockout-Test-Password-1";
    private static final String MFA_SECRET = "JBSWY3DPEHPK3PXP";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TotpService totpService;

    private String email;

    @BeforeEach
    void createManagerWithMfa() {
        email = "it-mfa-" + UUID.randomUUID().toString().substring(0, 8) + "@example.org";
        jdbcTemplate.update("""
                        INSERT INTO queenbee.utilisateur
                            (email, mot_de_passe_hash, nom, prenom, role, mfa_secret_chiffre, mfa_activee_le)
                        VALUES (?, ?, 'Test', 'Lockout', 'GESTIONNAIRE', ?, now())
                        """,
                email, passwordEncoder.encode(PASSWORD), totpService.encryptSecret(MFA_SECRET));
    }

    @Test
    void fiveWrongMfaCodesLockTheAccountEvenAcrossLogins() throws Exception {
        String mfaToken = loginAndGetMfaToken();
        for (int i = 0; i < 3; i++) {
            verifyMfa(mfaToken, wrongCode()).andExpect(status().isUnauthorized());
        }

        // Entering the password again must not give a fresh set of MFA attempts.
        mfaToken = loginAndGetMfaToken();
        verifyMfa(mfaToken, wrongCode()).andExpect(status().isUnauthorized());
        // The fifth failure locks the account and says so, with the unlock time.
        verifyMfa(mfaToken, wrongCode())
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/account-locked"))
                .andExpect(jsonPath("$.lockedUntil").exists());

        verifyMfa(mfaToken, totpService.generateCode(MFA_SECRET, Instant.now()))
                .andExpect(status().isLocked());
        Map<String, Object> account = jdbcTemplate.queryForMap(
                "SELECT tentatives_echouees, bloque_jusqu_a FROM queenbee.utilisateur WHERE email = ?", email);
        assertThat(account.get("tentatives_echouees")).isEqualTo(5);
        assertThat(account.get("bloque_jusqu_a")).isNotNull();
    }

    @Test
    void correctMfaCodeResetsTheCounter() throws Exception {
        String mfaToken = loginAndGetMfaToken();
        verifyMfa(mfaToken, wrongCode()).andExpect(status().isUnauthorized());

        verifyMfa(mfaToken, totpService.generateCode(MFA_SECRET, Instant.now()))
                .andExpect(status().isOk());

        Integer attempts = jdbcTemplate.queryForObject(
                "SELECT tentatives_echouees FROM queenbee.utilisateur WHERE email = ?", Integer.class, email);
        assertThat(attempts).isZero();
    }

    private String loginAndGetMfaToken() throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("mfaToken").asText();
    }

    private ResultActions verifyMfa(String mfaToken, String code) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/mfa/verifier")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("mfaToken", mfaToken, "code", code))));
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
}
