package com.queenbee.api.terrain.dto;

import com.queenbee.api.common.GeoUtils;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import com.queenbee.api.terrain.entity.Comportement;
import com.queenbee.api.terrain.entity.DecisionRecolte;
import com.queenbee.api.terrain.entity.Deplacement;
import com.queenbee.api.terrain.entity.EtatColonie;
import com.queenbee.api.terrain.entity.NiveauReserve;
import com.queenbee.api.terrain.entity.OrigineVisite;
import com.queenbee.api.terrain.entity.PhotoVisite;
import com.queenbee.api.terrain.entity.PresenceReine;
import com.queenbee.api.terrain.entity.Priorite;
import com.queenbee.api.terrain.entity.Recolte;
import com.queenbee.api.terrain.entity.Visite;

/**
 * Request and response DTOs for field visits, inspections, photos, harvests, and movements.
 */
public final class TerrainDtos {

    private TerrainDtos() {
    }

    public record CreateVisiteRequest(
            UUID idVisite,
            @NotNull UUID idRuche,
            @NotNull OrigineVisite origineVisite,
            LocalDate datePrevue,
            Priorite prioriteVisite,
            String motifVisite,
            Instant dateRealisation,
            EtatColonie etatGeneral,
            PresenceReine reinePresente,
            Comportement comportement,
            NiveauReserve reservesMiel,
            String observations,
            Boolean anomalieSignalee
    ) {
    }

    public record PatchVisiteRequest(
            @NotNull Integer versionVisite,
            LocalDate datePrevue,
            Priorite prioriteVisite,
            String motifVisite,
            Instant dateRealisation,
            EtatColonie etatGeneral,
            PresenceReine reinePresente,
            Comportement comportement,
            NiveauReserve reservesMiel,
            String observations,
            Boolean anomalieSignalee,
            Boolean annuler
    ) {
    }

    public record CreateInspectionRequest(
            UUID idVisite,
            @NotNull UUID idRuche,
            OrigineVisite origineVisite,
            Instant dateRealisation,
            @NotNull EtatColonie etatGeneral,
            @NotNull PresenceReine reinePresente,
            @NotNull Comportement comportement,
            @NotNull NiveauReserve reservesMiel,
            String observations,
            Boolean anomalieSignalee
    ) {
    }

    public record VisiteResponse(
            UUID idVisite,
            UUID idRuche,
            OrigineVisite origineVisite,
            LocalDate datePrevue,
            Priorite prioriteVisite,
            String motifVisite,
            Instant dateRealisation,
            EtatColonie etatGeneral,
            PresenceReine reinePresente,
            Comportement comportement,
            NiveauReserve reservesMiel,
            String observations,
            boolean anomalieSignalee,
            Instant visiteAnnuleeLe,
            Integer versionVisite
    ) {
        public static VisiteResponse from(Visite visite) {
            return new VisiteResponse(
                    visite.getIdVisite(),
                    visite.getIdRuche(),
                    visite.getOrigineVisite(),
                    visite.getDatePrevue(),
                    visite.getPrioriteVisite(),
                    visite.getMotifVisite(),
                    visite.getDateRealisation(),
                    visite.getEtatGeneral(),
                    visite.getReinePresente(),
                    visite.getComportement(),
                    visite.getReservesMiel(),
                    visite.getObservations(),
                    visite.isAnomalieSignalee(),
                    visite.getVisiteAnnuleeLe(),
                    visite.getVersionVisite()
            );
        }
    }

    public record PhotoVisiteResponse(
            UUID idPhoto,
            UUID idVisite,
            String cleStockage,
            Integer tailleOctets,
            Instant priseLe,
            Instant televerseeLe
    ) {
        public static PhotoVisiteResponse from(PhotoVisite photo) {
            return new PhotoVisiteResponse(
                    photo.getIdPhoto(),
                    photo.getIdVisite(),
                    photo.getCleStockage(),
                    photo.getTailleOctets(),
                    photo.getPriseLe(),
                    photo.getTeleverseeLe()
            );
        }
    }

    public record CreateRecolteRequest(
            UUID idRecolte,
            @NotNull UUID idRuche,
            @NotNull LocalDate dateRecolte,
            @NotNull @DecimalMin("0.00") BigDecimal quantiteKg
    ) {
    }

    public record ValidateRecolteRequest(
            @NotNull DecisionRecolte decisionRecolte,
            String commentaireDecision,
            @NotNull Integer versionRecolte
    ) {
    }

    public record RecolteResponse(
            UUID idRecolte,
            UUID idRuche,
            LocalDate dateRecolte,
            BigDecimal quantiteKg,
            DecisionRecolte decisionRecolte,
            Instant dateDecision,
            String commentaireDecision,
            Integer versionRecolte
    ) {
        public static RecolteResponse from(Recolte recolte) {
            return new RecolteResponse(
                    recolte.getIdRecolte(),
                    recolte.getIdRuche(),
                    recolte.getDateRecolte(),
                    recolte.getQuantiteKg(),
                    recolte.getDecisionRecolte(),
                    recolte.getDateDecision(),
                    recolte.getCommentaireDecision(),
                    recolte.getVersionRecolte()
            );
        }
    }

    public record CreateDeplacementRequest(
            UUID idDeplacement,
            @NotNull Instant dateDebutDeplacement,
            Instant dateFinDeplacement,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude
    ) {
    }

    public record DeplacementResponse(
            UUID idDeplacement,
            UUID idRuche,
            Instant dateDebutDeplacement,
            Instant dateFinDeplacement,
            Double latitude,
            Double longitude,
            Instant deplacementAnnuleLe,
            Integer versionDeplacement
    ) {
        public static DeplacementResponse from(Deplacement deplacement) {
            return new DeplacementResponse(
                    deplacement.getIdDeplacement(),
                    deplacement.getIdRuche(),
                    deplacement.getDateDebutDeplacement(),
                    deplacement.getDateFinDeplacement(),
                    GeoUtils.getLatitude(deplacement.getPositionDestination()),
                    GeoUtils.getLongitude(deplacement.getPositionDestination()),
                    deplacement.getDeplacementAnnuleLe(),
                    deplacement.getVersionDeplacement()
            );
        }
    }
}
