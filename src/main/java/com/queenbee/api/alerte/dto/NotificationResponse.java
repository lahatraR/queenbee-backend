package com.queenbee.api.alerte.dto;

import com.queenbee.api.alerte.entity.CanalNotification;
import com.queenbee.api.alerte.entity.Notification;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(
        UUID idNotification,
        CanalNotification canal,
        String titreNotification,
        String messageNotification,
        String lienProfond,
        Instant emiseLe,
        Instant envoyeeLe,
        String erreurEnvoi,
        Instant lueLe,
        UUID idAlerte,
        UUID idDestinataire
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getIdNotification(),
                n.getCanal(),
                n.getTitreNotification(),
                n.getMessageNotification(),
                n.getLienProfond(),
                n.getEmiseLe(),
                n.getEnvoyeeLe(),
                n.getErreurEnvoi(),
                n.getLueLe(),
                n.getIdAlerte(),
                n.getIdDestinataire()
        );
    }
}
