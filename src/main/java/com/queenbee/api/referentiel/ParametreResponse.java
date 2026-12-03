package com.queenbee.api.referentiel;

import java.math.BigDecimal;
import java.util.UUID;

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
