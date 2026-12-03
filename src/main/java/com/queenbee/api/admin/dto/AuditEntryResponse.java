package com.queenbee.api.admin.dto;

import com.queenbee.api.admin.entity.JournalAudit;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEntryResponse(
        Long idJournal,
        String action,
        String typeObjetAudit,
        String idObjetAudit,
        Map<String, Object> detailsAudit,
        String adresseIp,
        Instant horodatageAudit,
        UUID idUtilisateur
) {
    public static AuditEntryResponse from(JournalAudit entry) {
        return new AuditEntryResponse(
                entry.getIdJournal(),
                entry.getAction(),
                entry.getTypeObjetAudit(),
                entry.getIdObjetAudit(),
                entry.getDetailsAudit(),
                entry.getAdresseIp() != null ? entry.getAdresseIp().getHostAddress() : null,
                entry.getHorodatageAudit(),
                entry.getIdUtilisateur()
        );
    }
}
