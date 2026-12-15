package com.queenbee.api.admin;

import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Administration (users, audit, infrastructure) is reserved to the administrator.
 */
class AdminApiIntegrationTest extends AbstractIntegrationTest {

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/admin/utilisateurs", "/api/v1/admin/audit", "/api/v1/admin/infrastructure"})
    void administratorCanReadAdministration(String endpoint) throws Exception {
        mockMvc.perform(get(endpoint).header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(value = TestUser.class, names = {"APICULTEUR_AWA", "COORDINATEUR_SITE1", "GESTIONNAIRE"})
    void otherRolesCannotReadUsers(TestUser user) throws Exception {
        mockMvc.perform(get("/api/v1/admin/utilisateurs").header("Authorization", bearer(user)))
                .andExpect(status().isForbidden());
    }
}
