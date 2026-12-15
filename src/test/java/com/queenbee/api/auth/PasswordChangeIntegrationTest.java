package com.queenbee.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PUT /api/v1/moi/mot-de-passe: the current password is required, and the change
 * closes every session so the old password and old refresh tokens stop working.
 */
class PasswordChangeIntegrationTest extends AbstractIntegrationTest {

    private static final String OLD_PASSWORD = "Old-Password-2026";
    private static final String NEW_PASSWORD = "New-Password-2026";
    /** Cooperative of the demo beekeepers (dev seed data). */
    private static final UUID COOPERATIVE = UUID.fromString("a2000000-0000-4000-8000-000000000001");

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void createBeekeeper() {
        email = "it-pwd-" + UUID.randomUUID().toString().substring(0, 8) + "@example.org";
        // One statement: the database checks at commit that a beekeeper has an apiculteur row.
        jdbcTemplate.update("""
                        WITH created AS (
                            INSERT INTO queenbee.utilisateur (email, mot_de_passe_hash, nom, prenom, role)
                            VALUES (?, ?, 'Test', 'Password', 'APICULTEUR')
                            RETURNING id_utilisateur)
                        INSERT INTO queenbee.apiculteur (id_utilisateur, id_cooperative)
                        SELECT id_utilisateur, ? FROM created
                        """,
                email, passwordEncoder.encode(OLD_PASSWORD), COOPERATIVE);
    }

    @Test
    void changingThePasswordClosesSessionsAndOnlyTheNewPasswordWorks() throws Exception {
        JsonNode session = login(OLD_PASSWORD).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString().transform(this::readJson);
        String accessToken = session.get("accessToken").asText();
        String refreshToken = session.get("refreshToken").asText();

        changePassword(accessToken, OLD_PASSWORD, NEW_PASSWORD).andExpect(status().isNoContent());

        refresh(refreshToken).andExpect(status().isUnauthorized());
        login(OLD_PASSWORD).andExpect(status().isUnauthorized());
        login(NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void wrongCurrentPasswordIsA400ThatKeepsTheSessionOpen() throws Exception {
        JsonNode session = login(OLD_PASSWORD).andReturn().getResponse().getContentAsString()
                .transform(this::readJson);

        // 400 rather than 401: the session is valid, so the client must not sign the user out.
        changePassword(session.get("accessToken").asText(), "Not-The-Password", NEW_PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_CURRENT_PASSWORD"));

        refresh(session.get("refreshToken").asText()).andExpect(status().isOk());
    }

    @Test
    void shortNewPasswordFailsValidation() throws Exception {
        JsonNode session = login(OLD_PASSWORD).andReturn().getResponse().getContentAsString()
                .transform(this::readJson);

        changePassword(session.get("accessToken").asText(), OLD_PASSWORD, "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/validation"));
    }

    @Test
    void requiresAnAccessToken() throws Exception {
        mockMvc.perform(put("/api/v1/moi/mot-de-passe")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(OLD_PASSWORD, NEW_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    private ResultActions login(String password) throws Exception {
        // A mobile login returns the refresh token in the body, which the test needs.
        return mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        Map.of("email", email, "password", password, "platform", "ANDROID"))));
    }

    private ResultActions changePassword(String accessToken, String current, String next) throws Exception {
        return mockMvc.perform(put("/api/v1/moi/mot-de-passe")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(current, next)));
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))));
    }

    private String body(String current, String next) throws Exception {
        return objectMapper.writeValueAsString(Map.of("motDePasseActuel", current, "nouveauMotDePasse", next));
    }

    private JsonNode readJson(String json) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
