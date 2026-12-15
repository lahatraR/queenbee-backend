package com.queenbee.api.sync;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SyncApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void offlineVisitIsPushedOnceAndReplayIsIdempotent() throws Exception {
        String push = pushJson(UUID.randomUUID(), registerDevice(TestUser.APICULTEUR_AWA), Seed.RUCHE_AWA);

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(push))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idempotentReplay").value(false))
                .andExpect(jsonPath("$.nbRecus").value(1))
                .andExpect(jsonPath("$.nbRejetes").value(0));

        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(push))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idempotentReplay").value(true));
    }

    @Test
    void apiculteurCannotPushVisitForAnotherBeekeepersHive() throws Exception {
        mockMvc.perform(post("/api/v1/sync/push")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pushJson(UUID.randomUUID(), registerDevice(TestUser.APICULTEUR_AWA), Seed.RUCHE_FATOU)))
                .andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @EnumSource(TestUser.class)
    void everyRoleCanPullWithoutCursor(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/sync/pull").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nouveauCurseur").exists());
    }

    @Test
    void pullWithCursorReturnsOnlyRecentChanges() throws Exception {
        mockMvc.perform(get("/api/v1/sync/pull")
                        .param("curseur", "2099-01-01T00:00:00Z")
                        .header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visites").isEmpty())
                .andExpect(jsonPath("$.recoltes").isEmpty())
                .andExpect(jsonPath("$.deplacements").isEmpty());
    }

    private UUID registerDevice(TestUser user) throws Exception {
        String body = mockMvc.perform(post("/api/v1/moi/appareils")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateforme\":\"ANDROID\",\"versionApp\":\"0.1.0\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("idAppareil").asText());
    }

    private String pushJson(UUID syncId, UUID deviceId, UUID hiveId) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "idSynchronisation", syncId,
                "idAppareil", deviceId,
                "items", List.of(Map.of(
                        "typeObjet", "VISITE",
                        "idObjet", UUID.randomUUID(),
                        "versionClient", 0,
                        "payload", Map.of(
                                "idRuche", hiveId,
                                "origineVisite", "SPONTANEE",
                                "dateRealisation", "2026-12-14T10:00:00Z",
                                "etatGeneral", "MOYEN",
                                "reinePresente", "OUI",
                                "comportement", "CALME",
                                "reservesMiel", "FAIBLE",
                                "observations", "Offline integration test",
                                "anomalieSignalee", false)))));
    }
}
