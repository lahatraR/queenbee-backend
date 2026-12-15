package com.queenbee.api.alerte;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1, Seed.RUCHE_AWA);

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
                        .content(alertJson(Seed.RUCHE_AWA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void coordinatorTakesChargeOfAlertAndClosesIt() throws Exception {
        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1, Seed.RUCHE_AWA);

        updateAlert(TestUser.APICULTEUR_AWA, alertId, "{\"prendreEnCharge\":true}")
                .andExpect(status().isForbidden());
        updateAlert(TestUser.COORDINATEUR_SITE1, alertId, "{\"prendreEnCharge\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPrisEnChargePar").value(TestUser.COORDINATEUR_SITE1.id().toString()))
                .andExpect(jsonPath("$.priseEnChargeLe").isNotEmpty());
        updateAlert(TestUser.COORDINATEUR_SITE1, alertId,
                "{\"issueAlerte\":\"TRAITEE\",\"commentaireCloture\":\"Essaim récupéré\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueAlerte").value("TRAITEE"))
                .andExpect(jsonPath("$.clotureeLe").isNotEmpty());
    }

    @Test
    void managerTakesChargeOfAlert() throws Exception {
        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1, Seed.RUCHE_AWA);

        updateAlert(TestUser.GESTIONNAIRE, alertId, "{\"prendreEnCharge\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPrisEnChargePar").value(TestUser.GESTIONNAIRE.id().toString()));
    }

    @Test
    void administratorClosesAlertDirectly() throws Exception {
        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1, Seed.RUCHE_AWA);

        updateAlert(TestUser.ADMINISTRATEUR, alertId, "{\"issueAlerte\":\"IGNOREE\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idPrisEnChargePar").value(TestUser.ADMINISTRATEUR.id().toString()))
                .andExpect(jsonPath("$.issueAlerte").value("IGNOREE"));
    }

    @Test
    void coordinatorCannotHandleAlertOutsideOwnSite() throws Exception {
        UUID hiveOnOtherSite = createHiveOnOtherSite();
        UUID alertId = createAlert(TestUser.ADMINISTRATEUR, hiveOnOtherSite);

        updateAlert(TestUser.COORDINATEUR_SITE1, alertId, "{\"prendreEnCharge\":true}")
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

    @Test
    void databaseRejectsApiculteurAsAlertHandler() throws Exception {
        UUID alertId = createAlert(TestUser.COORDINATEUR_SITE1, Seed.RUCHE_AWA);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE queenbee.alerte SET id_pris_en_charge_par = ? WHERE id_alerte = ?",
                TestUser.APICULTEUR_AWA.id(), alertId))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("id_pris_en_charge_par");
    }

    private UUID createAlert(TestUser author, UUID hiveId) throws Exception {
        String body = mockMvc.perform(post("/api/v1/alertes")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alertJson(hiveId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("idAlerte").asText());
    }

    private ResultActions updateAlert(TestUser user, UUID alertId, String json) throws Exception {
        return mockMvc.perform(patch("/api/v1/alertes/{id}", alertId)
                .header("Authorization", bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private UUID createHiveOnOtherSite() throws Exception {
        String body = mockMvc.perform(post("/api/v1/ruches")
                        .header("Authorization", bearer(TestUser.ADMINISTRATEUR))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "codeRuche", "IT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                                "longitude", -7.55,
                                "latitude", 7.41,
                                "idSite", Seed.SITE_MAN,
                                "idTypeRuche", Seed.TYPE_RUCHE,
                                "idApiculteur", TestUser.APICULTEUR_AWA.id()))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("idRuche").asText());
    }

    private void registerPushDevice(TestUser user) throws Exception {
        mockMvc.perform(post("/api/v1/moi/appareils")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateforme\":\"ANDROID\",\"versionApp\":\"0.1.0\",\"jetonPush\":\"it-push-token\"}"))
                .andExpect(status().isCreated());
    }

    private String alertJson(UUID hiveId) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "idRuche", hiveId,
                "typeAlerte", "ESSAIMAGE",
                "sourceAlerte", "SEUIL",
                "graviteAlerte", "ELEVEE",
                "niveauConfiance", 0.9,
                "messageAlerte", "Risque d'essaimage (test d'intégration)"));
    }
}
