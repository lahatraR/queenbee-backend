package com.queenbee.api.db;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Production runs only db/migration. Demo data (accounts with a published
 * password, fake sites and hives) belongs in db/dev-data, loaded in dev and test.
 */
class ProductionMigrationsTest {

    private static final List<String> DEMO_ONLY_TABLES = List.of(
            "utilisateur", "appareil", "site", "cooperative", "ruche", "mesure", "alerte");

    @Test
    void productionMigrationsInsertNoDemoData() throws Exception {
        Resource[] migrations = new PathMatchingResourcePatternResolver()
                .getResources("classpath:db/migration/*.sql");
        assertThat(migrations).isNotEmpty();

        for (Resource migration : migrations) {
            String sql = migration.getContentAsString(StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
            for (String table : DEMO_ONLY_TABLES) {
                assertThat(seedStatementOn(table).matcher(sql).find())
                        .as("%s must not insert demo rows into %s", migration.getFilename(), table)
                        .isFalse();
            }
        }
    }

    /**
     * A seed statement starts a line; INSERTs indented inside trigger functions
     * (automatic alerts, for example) are schema logic and are allowed.
     */
    private static Pattern seedStatementOn(String table) {
        return Pattern.compile("(?m)^(insert into|update) (queenbee\\.)?" + table + "\\b");
    }
}
