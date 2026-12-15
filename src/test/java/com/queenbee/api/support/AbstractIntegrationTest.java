package com.queenbee.api.support;

import com.queenbee.api.common.Role;
import com.queenbee.api.security.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

import java.util.UUID;

/**
 * Base class for integration tests: full Spring context, real JWT security filter chain,
 * Flyway migrations applied to a PostGIS container shared by all test classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final PostgreSQLContainer<?> POSTGIS = new PostgreSQLContainer<>(
            DockerImageName.parse("postgis/postgis:16-3.4").asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("queenbee")
            .withUsername("queenbee")
            .withPassword("queenbee-test");

    static {
        POSTGIS.start();
    }

    @DynamicPropertySource
    static void datasourceProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGIS::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGIS::getUsername);
        registry.add("spring.datasource.password", POSTGIS::getPassword);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    /**
     * Issues an access token through the real {@link JwtService}, as after a completed login (and MFA for privileged roles).
     */
    protected String bearer(TestUser user) {
        return "Bearer " + jwtService.generateAccessToken(user.id(), user.role(), user.email(), true);
    }

    /**
     * Users created by the seed data, one per role.
     */
    public enum TestUser {
        APICULTEUR_AWA("b0000000-0000-4000-8000-000000000001", Role.APICULTEUR, "awa.diatta@example.org"),
        APICULTEUR_FATOU("b0000000-0000-4000-8000-000000000005", Role.APICULTEUR, "fatou.badji@example.org"),
        COORDINATEUR_SITE1("b0000000-0000-4000-8000-000000000002", Role.COORDINATEUR, "moussa.sane@example.org"),
        GESTIONNAIRE("b0000000-0000-4000-8000-000000000003", Role.GESTIONNAIRE, "claire.kouame@example.org"),
        ADMINISTRATEUR("b0000000-0000-4000-8000-000000000004", Role.ADMINISTRATEUR, "admin@beeafrica.example");

        private final UUID id;
        private final Role role;
        private final String email;

        TestUser(String id, Role role, String email) {
            this.id = UUID.fromString(id);
            this.role = role;
            this.email = email;
        }

        public UUID id() {
            return id;
        }

        public Role role() {
            return role;
        }

        public String email() {
            return email;
        }
    }

    /**
     * Seed identifiers used across integration tests.
     */
    public static final class Seed {
        public static final UUID SITE_CASAMANCE = UUID.fromString("a1000000-0000-4000-8000-000000000001");
        public static final UUID SITE_MAN = UUID.fromString("a1000000-0000-4000-8000-000000000002");
        public static final UUID TYPE_RUCHE = UUID.fromString("a4000000-0000-4000-8000-000000000001");
        public static final UUID RUCHE_AWA = UUID.fromString("a5000000-0000-4000-8000-000000000001");
        public static final UUID RUCHE_FATOU = UUID.fromString("a5000000-0000-4000-8000-000000000002");

        private Seed() {
        }
    }
}
