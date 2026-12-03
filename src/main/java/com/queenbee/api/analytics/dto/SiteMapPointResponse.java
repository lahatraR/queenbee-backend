package com.queenbee.api.analytics.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record SiteMapPointResponse(
        UUID idSite,
        String codeSite,
        String nomSite,
        String profilClimatique,
        double longitude,
        double latitude,
        long ruchesActives,
        long alertesOuvertes,
        BigDecimal scoreSanteMoyen
) {
}
