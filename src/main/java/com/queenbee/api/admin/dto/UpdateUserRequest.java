package com.queenbee.api.admin.dto;

import com.queenbee.api.common.Role;
import jakarta.validation.constraints.Email;

public record UpdateUserRequest(
        @Email String email,
        String telephone,
        String nom,
        String prenom,
        String langue,
        Role role
) {
}
