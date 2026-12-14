package com.queenbee.api.ruche.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Prediction;
import com.queenbee.api.ruche.entity.TypePrediction;

public record PredictionResponse(
        Long idPrediction,
        TypePrediction typePrediction,
        BigDecimal valeurPrediction,
        BigDecimal confiance,
        String versionModele,
        Instant calculeeLe,
        UUID idRuche
) {
    public static PredictionResponse from(Prediction prediction) {
        return new PredictionResponse(
                prediction.getIdPrediction(),
                prediction.getTypePrediction(),
                prediction.getValeurPrediction(),
                prediction.getConfiance(),
                prediction.getVersionModele(),
                prediction.getCalculeeLe(),
                prediction.getIdRuche()
        );
    }
}
