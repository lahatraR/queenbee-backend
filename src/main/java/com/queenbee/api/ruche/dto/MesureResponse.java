package com.queenbee.api.ruche.dto;

import com.queenbee.api.common.GeoUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Mesure;

public record MesureResponse(
        Long idMesure,
        Instant horodatageMesure,
        int compteurTrame,
        Double longitude,
        Double latitude,
        BigDecimal poidsKg,
        BigDecimal tempInterneC,
        BigDecimal tempExterneC,
        BigDecimal humiditePct,
        BigDecimal scoreAcoustique,
        Integer batteriePct,
        UUID idRuche
) {
    public static MesureResponse from(Mesure mesure) {
        return new MesureResponse(
                mesure.getIdMesure(),
                mesure.getHorodatageMesure(),
                mesure.getCompteurTrame(),
                GeoUtils.getLongitude(mesure.getPositionMesure()),
                GeoUtils.getLatitude(mesure.getPositionMesure()),
                mesure.getPoidsKg(),
                mesure.getTempInterneC(),
                mesure.getTempExterneC(),
                mesure.getHumiditePct(),
                mesure.getScoreAcoustique(),
                mesure.getBatteriePct(),
                mesure.getIdRuche()
        );
    }
}
