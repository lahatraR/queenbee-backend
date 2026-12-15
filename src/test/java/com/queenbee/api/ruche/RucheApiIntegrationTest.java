package com.queenbee.api.ruche;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class RucheApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @ParameterizedTest
    @EnumSource(TestUser.class)
    void everyRoleCanListHives(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/ruches").header("Authorization", bearer(user)))
                .andExpect(status().isOk());
    }

    @Test
    void apiculteurListsOnlyOwnHives() throws Exception {
        mockMvc.perform(get("/api/v1/ruches").header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].idApiculteur",
                        everyItem(is(TestUser.APICULTEUR_AWA.id().toString()))));
    }

    @Test
    void apiculteurCanReadOwnHiveAndMeasures() throws Exception {
        mockMvc.perform(get("/api/v1/ruches/{id}", Seed.RUCHE_AWA).header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idRuche").value(Seed.RUCHE_AWA.toString()));
        mockMvc.perform(get("/api/v1/ruches/{id}/mesures", Seed.RUCHE_AWA).header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isOk());
    }

    @Test
    void apiculteurCannotReadAnotherBeekeepersHive() throws Exception {
        mockMvc.perform(get("/api/v1/ruches/{id}", Seed.RUCHE_FATOU).header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/ruches/{id}/mesures", Seed.RUCHE_FATOU).header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void coordinatorReadsPredictionsOnOwnSite() throws Exception {
        mockMvc.perform(get("/api/v1/ruches/{id}/predictions", Seed.RUCHE_AWA).header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk());
    }

    @Test
    void coordinatorCannotAccessHiveOutsideOwnSite() throws Exception {
        UUID hiveOnOtherSite = createHive(TestUser.ADMINISTRATEUR, Seed.SITE_MAN, TestUser.APICULTEUR_AWA.id());

        mockMvc.perform(get("/api/v1/ruches/{id}", hiveOnOtherSite).header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/ruches/{id}", hiveOnOtherSite)
                        .header("Authorization", bearer(TestUser.COORDINATEUR_SITE1))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statutRuche\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/ruches/{id}", hiveOnOtherSite).header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isOk());
    }

    @Test
    void apiculteurCanCreateHiveOnlyForThemselves() throws Exception {
        createHive(TestUser.APICULTEUR_AWA, Seed.SITE_CASAMANCE, TestUser.APICULTEUR_AWA.id());

        mockMvc.perform(post("/api/v1/ruches")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hiveJson(Seed.SITE_CASAMANCE, TestUser.APICULTEUR_FATOU.id())))
                .andExpect(status().isForbidden());
    }

    @Test
    void apiculteurCannotReassignOwnHive() throws Exception {
        mockMvc.perform(put("/api/v1/ruches/{id}", Seed.RUCHE_AWA)
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idApiculteur\":\"" + TestUser.APICULTEUR_FATOU.id() + "\"}"))
                .andExpect(status().isForbidden());
    }

    private UUID createHive(TestUser author, UUID siteId, UUID beekeeperId) throws Exception {
        String body = mockMvc.perform(post("/api/v1/ruches")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hiveJson(siteId, beekeeperId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode created = objectMapper.readTree(body);
        return UUID.fromString(created.get("idRuche").asText());
    }

    private String hiveJson(UUID siteId, UUID beekeeperId) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "codeRuche", "IT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                "longitude", -7.55,
                "latitude", 7.41,
                "idSite", siteId,
                "idTypeRuche", Seed.TYPE_RUCHE,
                "idApiculteur", beekeeperId
        ));
    }
}
