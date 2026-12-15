package com.queenbee.api.rapport;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Impact reports are produced by the manager (CDC UC-G02); the administrator
 * keeps access for support. Coordinators and beekeepers have none.
 */
class RapportApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void managerGeneratesDownloadsAndSendsReport() throws Exception {
        UUID reportId = createReport(TestUser.GESTIONNAIRE);

        byte[] pdf = mockMvc.perform(get("/api/v1/rapports/{id}/pdf", reportId)
                        .header("Authorization", bearer(TestUser.GESTIONNAIRE)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        mockMvc.perform(post("/api/v1/rapports/{id}/envoi", reportId)
                        .header("Authorization", bearer(TestUser.GESTIONNAIRE))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("destinataires", List.of("partenaire@example.org")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("ENVOYE"))
                .andExpect(jsonPath("$.envoyeLe").isNotEmpty());
    }

    @Test
    void administratorGeneratesReport() throws Exception {
        createReport(TestUser.ADMINISTRATEUR);
    }

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"COORDINATEUR_SITE1", "APICULTEUR_AWA"})
    void otherRolesCannotUseReports(TestUser user) throws Exception {
        mockMvc.perform(post("/api/v1/rapports")
                        .header("Authorization", bearer(user))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reportJson()))
                .andExpect(status().isForbidden());

        UUID reportId = createReport(TestUser.GESTIONNAIRE);
        mockMvc.perform(get("/api/v1/rapports/{id}/pdf", reportId).header("Authorization", bearer(user)))
                .andExpect(status().isForbidden());
    }

    private UUID createReport(TestUser author) throws Exception {
        String body = mockMvc.perform(post("/api/v1/rapports")
                        .header("Authorization", bearer(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reportJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAuteur").value(author.id().toString()))
                .andExpect(jsonPath("$.statut").value("GENERE"))
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(objectMapper.readTree(body).get("idRapport").asText());
    }

    private String reportJson() throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "titre", "Rapport d'impact (test d'intégration)",
                "periodeDebut", "2026-01-01",
                "periodeFin", "2026-12-31"));
    }
}
