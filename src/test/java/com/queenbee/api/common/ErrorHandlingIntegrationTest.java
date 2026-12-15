package com.queenbee.api.common;

import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ErrorHandlingIntegrationTest extends AbstractIntegrationTest {

    @Test
    void malformedJsonIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/bad-request"))
                .andExpect(content().string(not(containsString("com.fasterxml"))));
    }

    @Test
    void invalidEnumValueIsBadRequestWithoutInternalClassNames() throws Exception {
        mockMvc.perform(post("/api/v1/inspections")
                        .header("Authorization", bearer(TestUser.APICULTEUR_AWA))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idRuche":"%s","etatGeneral":"EXCELLENT","reinePresente":"OUI",
                                 "comportement":"CALME","reservesMiel":"MOYEN"}
                                """.formatted(Seed.RUCHE_AWA)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("etatGeneral")))
                .andExpect(jsonPath("$.detail", containsString("BON")))
                .andExpect(content().string(not(containsString("com.queenbee"))));
    }

    @Test
    void invalidUuidInPathIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/ruches/not-a-uuid").header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail", containsString("id")));
    }

    @Test
    void unknownRouteIsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/does-not-exist").header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/not-found"));
    }

    @Test
    void unexposedActuatorEndpointIsNotFound() throws Exception {
        mockMvc.perform(get("/actuator/env").header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isNotFound());
    }

    @Test
    void unsupportedMethodIsMethodNotAllowedWithAllowHeader() throws Exception {
        mockMvc.perform(delete("/api/v1/ruches").header("Authorization", bearer(TestUser.ADMINISTRATEUR)))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.type").value("https://queenbee.api/errors/method-not-allowed"));
    }

    @Test
    void unsupportedMediaTypeIsRejected() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("email=x"))
                .andExpect(status().isUnsupportedMediaType());
    }
}
