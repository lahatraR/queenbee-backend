package com.queenbee.api.alerte;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AlerteApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void coordinatorCreatesAlertAndRecipientsAreNotified() throws Exception {
        registerPushDevice(TestUser.APICULTEUR_AWA);

        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1);

        Integer alerts = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM queenbee.alerte WHERE id_alerte = ?", Integer.class, alertId);
        Integer notifications = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM queenbee.notification WHERE id_alerte = ?", Integer.class, alertId);
        assertThat(alerts).isEqualTo(1);
        assertThat(notifications).isPositive();
    }

    @Test
    void apiculteurCannotCreateSystemAlert() throws Exception {
        mockMvc.perform(post("/api/v1/alertes")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiculteurReportsFieldIssueOnOwnHive() throws Exception {
        mockMvc.perform(post("/api/v1/alertes/signalements")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idRuche", Seed.RUCHE_AWA,
                                "typeAlerte", "AFFAIBLISSEMENT",
                                "messageAlerte", "Colonie affaiblie (test d'intégration)"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idRuche").value(Seed.RUCHE_AWA.toString()));
    }

    private UUID createAlert(TestUser author) throws Exception {
        String body = mockMvc.perform(post("/api/v1/alertes")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("idAlerte").asText());
    }

    private void registerPushDevice(TestUser user) throws Exception {
        mockMvc.perform(post("/api/v1/moi/appareils")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateforme\":\"ANDROID\",\"versionApp\":\"0.1.0\",\"jetonPush\":\"it-push-token\"}"))
                .andExpect(status().isCreated());
    }

    private String alertJson() throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "idRuche", Seed.RUCHE_AWA,
                "typeAlerte", "ESSAIMAGE",
                "sourceAlerte", "SEUIL",
                "graviteAlerte", "ELEVEE",
                "niveauConfiance", 0.9,
                "messageAlerte", "Risque d'essaimage (test d'intégration)"));
    }
}
