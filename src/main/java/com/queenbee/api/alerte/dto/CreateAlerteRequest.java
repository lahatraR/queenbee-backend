package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.SourceAlerte;
import com.queenbee.api.alerte.entity.TypeAlerte;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public record CreateAlerteRequest(
        @NotNull UUID idRuche,
        @NotNull TypeAlerte typeAlerte,
        @NotNull SourceAlerte sourceAlerte,
        @NotNull Gravite graviteAlerte,
        @DecimalMin("0.000") @DecimalMax("1.000") BigDecimal niveauConfiance,
        @NotBlank String messageAlerte,
        String recommandation
) {
}
