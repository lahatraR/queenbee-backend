package com.queenbee.api.analytics.dto;

import java.math.BigDecimal;

public record KpiSummaryResponse(
        long ruchesTotales,
        long ruchesActives,
        long alertesOuvertes,
        long alertesCritiquesOuvertes,
        BigDecimal recolteTotaleKg,
        long visitesRealisees,
        BigDecimal scoreSanteMoyen,
        long apiculteursActifs
) {
}
