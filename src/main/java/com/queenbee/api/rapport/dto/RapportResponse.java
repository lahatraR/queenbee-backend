package com.queenbee.api.rapport.dto;

import com.queenbee.api.rapport.entity.RapportImpact;
import com.queenbee.api.rapport.entity.StatutRapport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

public record RapportResponse(
        UUID idRapport,
        String titre,
        String typeRapport,
        LocalDate periodeDebut,
        LocalDate periodeFin,
        Map<String, Object> donneesResume,
        String cleStockage,
        StatutRapport statut,
        Instant genereLe,
        Instant envoyeLe,
        UUID idSite,
        UUID idCooperative,
        UUID idAuteur
) {
    public static RapportResponse from(RapportImpact r) {
        return new RapportResponse(
                r.getIdRapport(),
                r.getTitre(),
                r.getTypeRapport(),
                r.getPeriodeDebut(),
                r.getPeriodeFin(),
                r.getDonneesResume(),
                r.getCleStockage(),
                r.getStatut(),
                r.getGenereLe(),
                r.getEnvoyeLe(),
                r.getIdSite(),
                r.getIdCooperative(),
                r.getIdAuteur()
        );
    }
}
