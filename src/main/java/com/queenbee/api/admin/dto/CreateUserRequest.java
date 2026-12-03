package com.queenbee.api.admin.dto;

import com.queenbee.api.common.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateUserRequest(
        @NotBlank @Email String email,
        String telephone,
        @NotBlank @Size(min = 8) String motDePasse,
        @NotBlank String nom,
        @NotBlank String prenom,
        String langue,
        @NotNull Role role,
        UUID idCooperative,
        UUID idSite
) {
}
