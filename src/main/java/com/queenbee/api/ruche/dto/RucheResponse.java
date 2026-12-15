package com.queenbee.api.ruche.dto;

import com.queenbee.api.common.GeoUtils;

import java.time.LocalDate;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Ruche;
import com.queenbee.api.ruche.entity.StatutRuche;

public record RucheResponse(
        UUID idRuche,
        String codeRuche,
        Double longitude,
        Double latitude,
        int rayonTolerance,
        StatutRuche statutRuche,
        LocalDate dateInstallationRuche,
        UUID idSite,
        UUID idTypeRuche,
        UUID idApiculteur
) {
    public static RucheResponse from(Ruche ruche) {
        return new RucheResponse(
                ruche.getIdRuche(),
                ruche.getCodeRuche(),
                GeoUtils.getLongitude(ruche.getPositionReference()),
                GeoUtils.getLatitude(ruche.getPositionReference()),
                ruche.getRayonTolerance(),
                ruche.getStatutRuche(),
                ruche.getDateInstallationRuche(),
                ruche.getIdSite(),
                ruche.getIdTypeRuche(),
                ruche.getIdApiculteur()
        );
    }
}
