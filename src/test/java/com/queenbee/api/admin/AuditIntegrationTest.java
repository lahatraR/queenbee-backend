package com.queenbee.api.admin;

import com.queenbee.api.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Every mutating API call is written to journal_audit with the user who made it.
 */
class AuditIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void mutatingCallIsAuditedWithTheAuthenticatedUser() throws Exception {
        String uri = "/api/v1/moi/appareils";
        String pushToken = "audit-" + UUID.randomUUID();

        mockMvc.perform(post(uri)
                        .header("Authorization", bearer(TestUser.APICULTEUR_FATOU))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"plateforme\":\"ANDROID\",\"versionApp\":\"0.1.0\",\"jetonPush\":\"" + pushToken + "\"}"))
                .andExpect(status().isCreated());

        UUID auditedUser = jdbcTemplate.queryForObject("""
                        SELECT id_utilisateur FROM queenbee.journal_audit
                        WHERE details_audit ->> 'uri' = ?
                        ORDER BY id_journal DESC LIMIT 1
                        """, UUID.class, uri);
        assertThat(auditedUser).isEqualTo(TestUser.APICULTEUR_FATOU.id());
    }
}
