package com.queenbee.api.referentiel;

import java.time.LocalDate;
import java.util.UUID;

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
