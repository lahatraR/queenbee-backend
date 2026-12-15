package com.queenbee.api.ruche.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;
import com.queenbee.api.ruche.entity.StatutRuche;

public record CreateRucheRequest(
        @NotBlank @Size(max = 30) String codeRuche,
        @NotNull Double longitude,
        @NotNull Double latitude,
        @Min(1) Integer rayonTolerance,
        StatutRuche statutRuche,
        LocalDate dateInstallationRuche,
        @NotNull UUID idSite,
        @NotNull UUID idTypeRuche,
        @NotNull UUID idApiculteur
) {
}
