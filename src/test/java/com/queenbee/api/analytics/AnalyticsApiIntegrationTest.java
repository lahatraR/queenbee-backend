package com.queenbee.api.analytics;

import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
}
