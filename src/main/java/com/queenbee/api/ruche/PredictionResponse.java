package com.queenbee.api.ruche;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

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
