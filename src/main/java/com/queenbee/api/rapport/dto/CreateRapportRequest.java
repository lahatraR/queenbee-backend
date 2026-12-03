package com.queenbee.api.rapport.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record CreateRapportRequest(
        @NotBlank @Size(max = 200) String titre,
        String typeRapport,
        @NotNull LocalDate periodeDebut,
        @NotNull LocalDate periodeFin,
        UUID idSite,
        UUID idCooperative
) {
}
