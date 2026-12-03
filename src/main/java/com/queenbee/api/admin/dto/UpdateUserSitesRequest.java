package com.queenbee.api.admin.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateUserSitesRequest(
        @NotNull UUID idSite
) {
}
