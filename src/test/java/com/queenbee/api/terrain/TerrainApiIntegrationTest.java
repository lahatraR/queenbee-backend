package com.queenbee.api.terrain;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TerrainApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void apiculteurRecordsInspectionOnOwnHive() throws Exception {
        mockMvc.perform(post("/api/v1/inspections")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inspectionJson(Seed.RUCHE_AWA)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idRuche").value(Seed.RUCHE_AWA.toString()));
    }

    @Test
    void apiculteurCannotRecordInspectionOnAnotherBeekeepersHive() throws Exception {
        mockMvc.perform(post("/api/v1/inspections")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inspectionJson(Seed.RUCHE_FATOU)))
                .andExpect(status().isForbidden());
    }

    @Test
    void coordinatorListsVisitsAndHiveInspections() throws Exception {
        mockMvc.perform(get("/api/v1/visites").header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/ruches/{id}/inspections", Seed.RUCHE_AWA).header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk());
    }

    @Test
    void coordinatorPlansVisit() throws Exception {
        mockMvc.perform(post("/api/v1/visites")
                        .header("Authorization", bearer(TestUser.COORDINATEUR_SITE1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idRuche", Seed.RUCHE_AWA,
                                "origineVisite", "PLANIFICATION",
                                "datePrevue", "2026-12-20",
                                "prioriteVisite", "HAUTE",
                                "motifVisite", "Integration test"))))
                .andExpect(status().isCreated());
    }

    @Test
    void harvestIsDeclaredByBeekeeperAndValidatedByCoordinatorOnly() throws Exception {
        String body = mockMvc.perform(post("/api/v1/recoltes")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idRuche", Seed.RUCHE_AWA,
                                "dateRecolte", "2026-12-14",
                                "quantiteKg", 12.5))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode harvest = objectMapper.readTree(body);
        UUID harvestId = UUID.fromString(harvest.get("idRecolte").asText());
        String validation = objectMapper.writeValueAsString(Map.of(
                "decisionRecolte", "VALIDEE",
                "versionRecolte", harvest.get("versionRecolte").asInt()));

        mockMvc.perform(get("/api/v1/recoltes").header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk());
        mockMvc.perform(patch("/api/v1/recoltes/{id}/validation", harvestId)
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validation))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/recoltes/{id}/validation", harvestId)
                        .header("Authorization", bearer(TestUser.COORDINATEUR_SITE1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validation))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.decisionRecolte").value("VALIDEE"));
    }

    @Test
    void apiculteurCannotDeclareHarvestOnAnotherBeekeepersHive() throws Exception {
        mockMvc.perform(post("/api/v1/recoltes")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "idRuche", Seed.RUCHE_FATOU,
                                "dateRecolte", "2026-12-14",
                                "quantiteKg", 5))))
                .andExpect(status().isForbidden());
    }

    private String inspectionJson(UUID hiveId) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "idRuche", hiveId,
                "dateRealisation", "2026-12-14T09:00:00Z",
                "etatGeneral", "BON",
                "reinePresente", "OUI",
                "comportement", "CALME",
                "reservesMiel", "MOYEN",
                "observations", "Integration test"));
    }
}
