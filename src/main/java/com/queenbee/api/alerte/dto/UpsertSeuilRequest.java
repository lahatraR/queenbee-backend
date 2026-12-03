package com.queenbee.api.alerte.dto;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record UpsertSeuilRequest(
        @NotNull UUID idTypeRuche,
        @NotNull UUID idSite,
        @NotNull UUID idParametre,
        @NotNull BigDecimal valeurSeuil,
        Boolean actifSeuil
) {
}
