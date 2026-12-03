package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.IssueAlerte;

public record UpdateAlerteRequest(
        Boolean prendreEnCharge,
        IssueAlerte issueAlerte,
        String commentaireCloture
) {
}
