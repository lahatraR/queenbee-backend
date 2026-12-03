package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.TypeAlerte;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record SignalementRequest(
        @NotNull UUID idRuche,
        @NotNull TypeAlerte typeAlerte,
        Gravite graviteAlerte,
        @NotBlank String messageAlerte,
        String recommandation
) {
}
