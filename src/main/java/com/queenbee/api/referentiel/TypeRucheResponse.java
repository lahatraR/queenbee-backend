package com.queenbee.api.referentiel;

import java.util.UUID;

public record TypeRucheResponse(
        UUID idTypeRuche,
        String libelleTypeRuche
) {
    public static TypeRucheResponse from(TypeRuche typeRuche) {
        return new TypeRucheResponse(typeRuche.getIdTypeRuche(), typeRuche.getLibelleTypeRuche());
    }
}
