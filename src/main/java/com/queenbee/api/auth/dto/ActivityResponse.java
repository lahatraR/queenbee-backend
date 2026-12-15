package com.queenbee.api.auth.dto;

import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.auth.service.TypeActivite;

import java.time.Instant;

/**
 * One line of the signed-in user's activity history.
 *
 * @param objet kind of object acted on (e.g. "Ruche"), useful for {@link TypeActivite#AUTRE}
 */
public record ActivityResponse(
        Instant horodatage,
        TypeActivite type,
        String objet,
        String adresseIp
) {
    public static ActivityResponse from(JournalAudit entry) {
        return new ActivityResponse(
                entry.getHorodatageAudit(),
                TypeActivite.fromAuditAction(entry.getAction()),
                entry.getTypeObjetAudit(),
                entry.getAdresseIp() != null ? entry.getAdresseIp().getHostAddress() : null
        );
    }
}
