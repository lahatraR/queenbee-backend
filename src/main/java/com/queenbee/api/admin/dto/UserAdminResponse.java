package com.queenbee.api.admin.dto;

import com.queenbee.api.common.Role;

import java.time.Instant;
import java.util.UUID;

public record UserAdminResponse(
        UUID idUtilisateur,
        String email,
        String telephone,
        String nom,
        String prenom,
        String langue,
        Role role,
        String statutCompte,
        boolean mfaActive,
        Instant compteCreeLe,
        Instant desactiveLe
) {
}
