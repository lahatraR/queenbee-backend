package com.queenbee.api.db;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.auth.service.TotpService;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The demo accounts documented in the README can log in for real, MFA included,
 * with the dev password and the dev TOTP secret.
 */
class DemoAccountsIntegrationTest extends AbstractIntegrationTest {

    static final String DEV_PASSWORD = "QueenBee2026!";
    /** Dev-only and published in the README on purpose; the demo data never reaches production. */
    static final String DEV_TOTP_SECRET = "BAOAAXBI7B2RTI7SAEYQ35IJCKUR6JRN"; // gitleaks:allow

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"COORDINATEUR_SITE1", "GESTIONNAIRE", "ADMINISTRATEUR"})
    void privilegedDemoAccountLogsInWithMfa(TestUser user) throws Exception {
        JsonNode challenge = login(user);
        assertThat(challenge.get("mfaRequired").asBoolean()).isTrue();

        String body = mockMvc.perform(post("/api/v1/auth/mfa/verifier")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "mfaToken", challenge.get("mfaToken").asText(),
                                "code", totpService.generateCode(DEV_TOTP_SECRET, Instant.now())))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(body).get("accessToken").asText()).isNotBlank();
    }

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"APICULTEUR_AWA", "APICULTEUR_FATOU"})
    void beekeeperDemoAccountLogsInWithPassword(TestUser user) throws Exception {
        JsonNode session = login(user);
        assertThat(session.get("mfaRequired").asBoolean()).isFalse();
        assertThat(session.get("accessToken").asText()).isNotBlank();
    }

    private JsonNode login(TestUser user) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.email(), "password", DEV_PASSWORD))))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }
}
