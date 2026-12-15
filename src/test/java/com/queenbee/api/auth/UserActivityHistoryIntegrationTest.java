package com.queenbee.api.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * GET /api/v1/moi/historique: the user's own logins and changes, from the audit log.
 */
class UserActivityHistoryIntegrationTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "QueenBee2026!";

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void aLoginAndAProfileChangeShowUpNewestFirst() throws Exception {
        TestUser awa = TestUser.APICULTEUR_AWA;
        login(awa.email());

        JsonNode profile = json(mockMvc.perform(get("/api/v1/moi").header("Authorization", bearer(awa)))
                .andExpect(status().isOk()).andReturn());
        mockMvc.perform(put("/api/v1/moi")
                        .header("Authorization", bearer(awa))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "nom", profile.get("nom").asText(),
                                "prenom", profile.get("prenom").asText(),
                                "langue", profile.get("langue").asText()))))
                .andExpect(status().isOk());

        JsonNode content = history(awa).get("content");
        assertThat(content.get(0).get("type").asText()).isEqualTo("MODIFICATION_PROFIL");
        assertThat(content.get(1).get("type").asText()).isEqualTo("CONNEXION");
        assertThat(content.get(1).get("adresseIp").asText()).isNotBlank();
    }

    @Test
    void tokenRefreshesStayOutOfTheHistory() throws Exception {
        TestUser fatou = TestUser.APICULTEUR_FATOU;
        MvcResult login = login(fatou.email());
        Cookie refreshCookie = login.getResponse().getCookie("qb_refresh_token");

        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie)).andExpect(status().isOk());

        Integer refreshes = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM queenbee.journal_audit WHERE action = 'POST:refresh' AND id_utilisateur = ?",
                Integer.class, fatou.id());
        assertThat(refreshes).isPositive();
        JsonNode latest = history(fatou).get("content").get(0);
        assertThat(latest.get("type").asText()).isEqualTo("CONNEXION");
    }

    @Test
    void aPasswordStepWaitingForMfaIsNotALogin() throws Exception {
        TestUser claire = TestUser.GESTIONNAIRE;
        long before = maxAuditId();

        login(claire.email());

        Map<String, Object> entry = jdbcTemplate.queryForMap(
                "SELECT action, id_utilisateur FROM queenbee.journal_audit WHERE id_journal > ? ORDER BY id_journal LIMIT 1",
                before);
        assertThat(entry.get("action")).isEqualTo("POST:login");
        assertThat(entry.get("id_utilisateur")).isNull();
    }

    @Test
    void theHistoryRequiresASignedInUser() throws Exception {
        mockMvc.perform(get("/api/v1/moi/historique")).andExpect(status().isUnauthorized());
    }

    private MvcResult login(String email) throws Exception {
        return mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
    }

    private JsonNode history(TestUser user) throws Exception {
        return json(mockMvc.perform(get("/api/v1/moi/historique").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andReturn());
    }

    private JsonNode json(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long maxAuditId() {
        Long max = jdbcTemplate.queryForObject("SELECT coalesce(max(id_journal), 0) FROM queenbee.journal_audit", Long.class);
        return max == null ? 0 : max;
    }
}
