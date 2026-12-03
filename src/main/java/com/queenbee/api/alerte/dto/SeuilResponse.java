package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.SeuilAlerte;

import java.math.BigDecimal;
import java.util.UUID;

public record SeuilResponse(
        UUID idSeuil,
        BigDecimal valeurSeuil,
        boolean actifSeuil,
        UUID idTypeRuche,
        UUID idSite,
        UUID idParametre
) {
    public static SeuilResponse from(SeuilAlerte s) {
        return new SeuilResponse(
                s.getIdSeuil(),
                s.getValeurSeuil(),
                s.isActifSeuil(),
                s.getIdTypeRuche(),
                s.getIdSite(),
                s.getIdParametre()
        );
    }
}
