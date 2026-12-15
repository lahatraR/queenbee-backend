package com.queenbee.api.support;

import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The OpenAPI contract is what the web and mobile apps are generated from.
 */
class OpenApiIntegrationTest extends AbstractIntegrationTest {

    @Test
    void authenticatedUserIsNotExposedAsARequestParameter() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/ruches'].get").exists())
                // Guards the filter itself: a real query parameter is found.
                .andExpect(jsonPath("$..parameters[?(@.name == 'siteId')]", not(empty())))
                .andExpect(jsonPath("$..parameters[?(@.name == 'user')]", empty()));
    }
}
