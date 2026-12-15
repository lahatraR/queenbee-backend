package com.queenbee.api.analytics;

import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Analytics are for the coordinator (own site, CDC UC-C01), the manager
 * (multi-site, CDC UC-G01) and the administrator. Beekeepers have none.
 */
class AnalyticsApiIntegrationTest extends AbstractIntegrationTest {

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
}
