package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.Alerte;
import com.queenbee.api.alerte.entity.Gravite;
import com.queenbee.api.alerte.entity.IssueAlerte;
import com.queenbee.api.alerte.entity.SourceAlerte;
import com.queenbee.api.alerte.entity.TypeAlerte;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record AlerteResponse(
        UUID idAlerte,
        TypeAlerte typeAlerte,
        SourceAlerte sourceAlerte,
        Gravite graviteAlerte,
        BigDecimal niveauConfiance,
        String messageAlerte,
        String recommandation,
        Instant declencheeLe,
        Instant priseEnChargeLe,
        Instant clotureeLe,
        IssueAlerte issueAlerte,
        String commentaireCloture,
        UUID idRuche,
        UUID idPrisEnChargePar,
        String statutAlerte
) {
    public static AlerteResponse from(Alerte a) {
        String statut = a.getIssueAlerte() != null
                ? a.getIssueAlerte().name()
                : (a.getIdPrisEnChargePar() != null ? "PRISE_EN_CHARGE" : "NOUVELLE");
        return new AlerteResponse(
                a.getIdAlerte(),
                a.getTypeAlerte(),
                a.getSourceAlerte(),
                a.getGraviteAlerte(),
                a.getNiveauConfiance(),
                a.getMessageAlerte(),
                a.getRecommandation(),
                a.getDeclencheeLe(),
                a.getPriseEnChargeLe(),
                a.getClotureeLe(),
                a.getIssueAlerte(),
                a.getCommentaireCloture(),
                a.getIdRuche(),
                a.getIdPrisEnChargePar(),
                statut
        );
    }
}
