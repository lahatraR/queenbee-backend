package com.queenbee.api.security;

import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outside the dev and test profiles, refuses to start while a secret still has
 * the example value copied from {@code .env.example} (they all contain "change-me").
 */
@Component
@Profile("!dev & !test")
public class ExampleSecretsGuard {

    static final String EXAMPLE_MARKER = "change-me";

    static final List<String> SECRET_PROPERTIES = List.of(
            "spring.datasource.password",
            "queenbee.jwt.secret",
            "queenbee.mfa.encryption-key",
            "queenbee.storage.secret-key"
    );

    public ExampleSecretsGuard(Environment environment) {
        for (String property : SECRET_PROPERTIES) {
            String value = environment.getProperty(property);
            if (value != null && value.contains(EXAMPLE_MARKER)) {
                throw new IllegalStateException(property
                        + " still has the example value from .env.example; set a real secret");
            }
        }
    }
}
