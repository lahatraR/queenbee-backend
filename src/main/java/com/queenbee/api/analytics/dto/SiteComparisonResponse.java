package com.queenbee.api.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SiteComparisonResponse(
        UUID idSite,
        String codeSite,
        String nomSite,
        String codePays,
        long ruchesActives,
        long alertesOuvertes,
        BigDecimal recolteTotaleKg,
        BigDecimal scoreSanteMoyen
) {
}
