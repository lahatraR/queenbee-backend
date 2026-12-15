package com.queenbee.api.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExampleSecretsGuardTest {

    @Test
    void rejectsExampleValueCopiedFromEnvExample() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("queenbee.jwt.secret", "change-me-with-a-long-random-value-at-least-32-bytes");

        assertThatThrownBy(() -> new ExampleSecretsGuard(environment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("queenbee.jwt.secret");
    }

    @Test
    void acceptsRealSecrets() {
        String realValue = "x".repeat(48);
        MockEnvironment environment = new MockEnvironment();
        ExampleSecretsGuard.SECRET_PROPERTIES.forEach(property -> environment.setProperty(property, realValue));

        assertThatCode(() -> new ExampleSecretsGuard(environment)).doesNotThrowAnyException();
    }
}
