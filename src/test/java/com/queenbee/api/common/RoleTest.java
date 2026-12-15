package com.queenbee.api.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTest {

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"COORDINATEUR", "GESTIONNAIRE", "ADMINISTRATEUR"})
    void privilegedRolesRequireMfa(Role role) {
        assertThat(role.requiresMfa()).isTrue();
    }

    @Test
    void beekeeperDoesNotRequireMfa() {
        assertThat(Role.APICULTEUR.requiresMfa()).isFalse();
    }
}
