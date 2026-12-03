package com.queenbee.api.ruche;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateRucheRequest(
        @Size(max = 30) String codeRuche,
        Double longitude,
        Double latitude,
        @Min(1) Integer rayonTolerance,
        StatutRuche statutRuche,
        LocalDate dateInstallationRuche,
        UUID idSite,
        UUID idTypeRuche,
        UUID idApiculteur
) {
}
