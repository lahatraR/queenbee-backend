package com.queenbee.api.referentiel.dto;

import java.util.UUID;
import com.queenbee.api.referentiel.entity.TypeRuche;

public record TypeRucheResponse(
        UUID idTypeRuche,
        String libelleTypeRuche
) {
    public static TypeRucheResponse from(TypeRuche typeRuche) {
        return new TypeRucheResponse(typeRuche.getIdTypeRuche(), typeRuche.getLibelleTypeRuche());
    }
}
