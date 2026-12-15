package com.queenbee.api.support;

import com.queenbee.api.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApplicationSmokeIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private JwtService jwtService;

    @Test
    void flywayMigrationsAreApplied() {
        Integer failed = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM queenbee.flyway_schema_history WHERE NOT success", Integer.class);
        Integer users = jdbcTemplate.queryForObject("SELECT count(*) FROM queenbee.utilisateur", Integer.class);

        assertThat(failed).isZero();
        assertThat(users).isPositive();
    }

    @Test
    void healthEndpointIsPublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void protectedEndpointRequiresToken() throws Exception {
        mockMvc.perform(get("/api/v1/moi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mfaChallengeTokenIsNotAcceptedAsAccessToken() throws Exception {
        TestUser coordinator = TestUser.COORDINATEUR_SITE1;
        String challenge = jwtService.generateMfaChallengeToken(coordinator.id(), coordinator.role(), coordinator.email());

        mockMvc.perform(get("/api/v1/moi").header("Authorization", "Bearer " + challenge))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validAccessTokenReachesProtectedEndpoint() throws Exception {
        mockMvc.perform(get("/api/v1/moi").header("Authorization", bearer(TestUser.APICULTEUR_AWA)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(TestUser.APICULTEUR_AWA.email()));
    }
}
