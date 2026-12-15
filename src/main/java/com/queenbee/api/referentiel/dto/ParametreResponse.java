package com.queenbee.api.referentiel.dto;

import java.math.BigDecimal;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.Parametre;

public record ParametreResponse(
        UUID idParametre,
        String codeParametre,
        String libelleParametre,
        String unite,
        BigDecimal valeurDefaut
) {
    public static ParametreResponse from(Parametre parametre) {
        return new ParametreResponse(
                parametre.getIdParametre(),
                parametre.getCodeParametre(),
                parametre.getLibelleParametre(),
                parametre.getUnite(),
                parametre.getValeurDefaut()
        );
    }
}
