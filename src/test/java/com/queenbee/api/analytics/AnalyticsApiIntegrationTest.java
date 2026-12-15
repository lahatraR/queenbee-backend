package com.queenbee.api.analytics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Analytics are for the coordinator (own site, CDC UC-C01), the manager
 * (multi-site, CDC UC-G01) and the administrator. Beekeepers have none.
 */
class AnalyticsApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"COORDINATEUR_SITE1", "GESTIONNAIRE", "ADMINISTRATEUR"})
    void kpisAreAvailable(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/analytics/kpis").header("Authorization", bearer(user)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"COORDINATEUR_SITE1", "GESTIONNAIRE", "ADMINISTRATEUR"})
    void siteComparisonListsAccessibleSites(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/analytics/comparaison").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isNotEmpty());
    }

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"COORDINATEUR_SITE1", "GESTIONNAIRE", "ADMINISTRATEUR"})
    void mapPointsListAccessibleSites(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/analytics/carte").header("Authorization", bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isNotEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/analytics/kpis", "/api/v1/analytics/comparaison", "/api/v1/analytics/carte"})
    void apiculteurHasNoAnalytics(String endpoint) throws Exception {
        mockMvc.perform(get(endpoint).header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void coordinatorSeesOnlyOwnSite() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/comparaison").header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idSite").value(Seed.SITE_CASAMANCE.toString()));
        mockMvc.perform(get("/api/v1/analytics/carte").header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].idSite").value(Seed.SITE_CASAMANCE.toString()));
        mockMvc.perform(get("/api/v1/analytics/kpis")
                        .param("siteId", Seed.SITE_MAN.toString())
                        .header("Authorization", bearer(TestUser.COORDINATEUR_SITE1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerComparesAllSites() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/comparaison").header("Authorization", bearer(TestUser.GESTIONNAIRE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].idSite", hasItems(Seed.SITE_CASAMANCE.toString(), Seed.SITE_MAN.toString())));
    }

    @Test
    void kpisMatchTheDatabaseForEachScope() throws Exception {
        assertKpisMatchDatabase(kpis(TestUser.COORDINATEUR_SITE1, null), Seed.SITE_CASAMANCE);
        assertKpisMatchDatabase(kpis(TestUser.GESTIONNAIRE, null), null);
        assertKpisMatchDatabase(kpis(TestUser.GESTIONNAIRE, Seed.SITE_MAN), Seed.SITE_MAN);
    }

    private JsonNode kpis(TestUser user, UUID siteId) throws Exception {
        var request = get("/api/v1/analytics/kpis").header("Authorization", bearer(user));
        if (siteId != null) {
            request.param("siteId", siteId.toString());
        }
        String body = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    /** Expected values are counted directly in the database; a null site means all sites. */
    private void assertKpisMatchDatabase(JsonNode kpis, UUID siteId) {
        String hiveScope = siteId == null ? "TRUE" : "r.id_site = '" + siteId + "'";
        assertThat(kpis.get("ruchesTotales").asLong()).isEqualTo(count(
                "SELECT count(*) FROM queenbee.ruche r WHERE " + hiveScope));
        assertThat(kpis.get("ruchesActives").asLong()).isEqualTo(count(
                "SELECT count(*) FROM queenbee.ruche r WHERE r.statut_ruche = 'ACTIVE' AND " + hiveScope));
        assertThat(kpis.get("alertesOuvertes").asLong()).isEqualTo(count(
                "SELECT count(*) FROM queenbee.alerte a JOIN queenbee.ruche r USING (id_ruche) "
                        + "WHERE a.cloturee_le IS NULL AND " + hiveScope));
        assertThat(kpis.get("alertesCritiquesOuvertes").asLong()).isEqualTo(count(
                "SELECT count(*) FROM queenbee.alerte a JOIN queenbee.ruche r USING (id_ruche) "
                        + "WHERE a.cloturee_le IS NULL AND a.gravite_alerte = 'CRITIQUE' AND " + hiveScope));
        assertThat(kpis.get("visitesRealisees").asLong()).isEqualTo(count(
                "SELECT count(*) FROM queenbee.visite v JOIN queenbee.ruche r USING (id_ruche) "
                        + "WHERE v.date_realisation IS NOT NULL AND v.visite_annulee_le IS NULL AND " + hiveScope));
        assertThat(kpis.get("apiculteursActifs").asLong()).isEqualTo(count(
                "SELECT count(DISTINCT r.id_apiculteur) FROM queenbee.ruche r WHERE " + hiveScope));
        BigDecimal harvest = jdbcTemplate.queryForObject(
                "SELECT COALESCE(sum(rc.quantite_kg), 0) FROM queenbee.recolte rc JOIN queenbee.ruche r USING (id_ruche) "
                        + "WHERE (rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE') AND " + hiveScope,
                BigDecimal.class);
        assertThat(kpis.get("recolteTotaleKg").decimalValue()).isEqualByComparingTo(harvest);
    }

    private long count(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }
}
