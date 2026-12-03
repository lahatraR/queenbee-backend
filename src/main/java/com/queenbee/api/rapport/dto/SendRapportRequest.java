package com.queenbee.api.rapport.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record SendRapportRequest(
        @NotEmpty List<@Email String> destinataires
) {
}
