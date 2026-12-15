package com.queenbee.api.referentiel.dto;

import java.time.LocalDate;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.Cooperative;

public record CooperativeResponse(
        UUID idCooperative,
        String nomCooperative,
        String localite,
        String telephoneCooperative,
        String emailCooperative,
        LocalDate dateAdhesion,
        boolean actifCooperative
) {
    public static CooperativeResponse from(Cooperative coop) {
        return new CooperativeResponse(
                coop.getIdCooperative(),
                coop.getNomCooperative(),
                coop.getLocalite(),
                coop.getTelephoneCooperative(),
                coop.getEmailCooperative(),
                coop.getDateAdhesion(),
                coop.isActifCooperative()
        );
    }
}
