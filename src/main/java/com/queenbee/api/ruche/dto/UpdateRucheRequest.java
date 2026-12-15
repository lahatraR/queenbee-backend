package com.queenbee.api.ruche.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;
import com.queenbee.api.ruche.entity.StatutRuche;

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
