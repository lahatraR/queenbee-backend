package com.queenbee.api.alerte.service;

import com.queenbee.api.alerte.dto.NotificationResponse;
import com.queenbee.api.alerte.entity.Alerte;
import com.queenbee.api.alerte.entity.CanalNotification;
import com.queenbee.api.alerte.entity.Notification;
import com.queenbee.api.alerte.repository.NotificationRepository;
import com.queenbee.api.common.PageResponse;
import com.queenbee.api.common.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Dispatches alert notifications across In-App, FCM Push, Email, and n8n/Webhook channels
 * using Spring's {@link RestClient}, and manages user notification inbox state.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;
    private final JdbcTemplate jdbcTemplate;
    private final RestClient restClient;
    private final String n8nWebhookUrl;
    private final String fcmEndpointUrl;
    private final String emailWebhookUrl;

    @Autowired
    public NotificationService(
            NotificationRepository notificationRepository,
            JdbcTemplate jdbcTemplate,
            @Autowired(required = false) RestClient.Builder restClientBuilder,
            @Value("${queenbee.notifications.n8n-webhook-url:}") String n8nWebhookUrl,
            @Value("${queenbee.notifications.fcm-url:}") String fcmEndpointUrl,
            @Value("${queenbee.notifications.email-url:}") String emailWebhookUrl) {
        this.notificationRepository = notificationRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.restClient = (restClientBuilder != null ? restClientBuilder : RestClient.builder()).build();
        this.n8nWebhookUrl = n8nWebhookUrl;
        this.fcmEndpointUrl = fcmEndpointUrl;
        this.emailWebhookUrl = emailWebhookUrl;
    }

    @Transactional
    public void dispatchForAlert(Alerte alerte) {
        List<UUID> recipients = resolveRecipientsForHive(alerte.getIdRuche());
        String title = buildTitle(alerte);
        String deepLink = "/alertes/" + alerte.getIdAlerte();

        for (UUID recipientId : recipients) {
            Notification inApp = createAndSave(alerte, recipientId, CanalNotification.IN_APP, title, deepLink, true);
            log.debug("In-app notification {} created for user {}", inApp.getIdNotification(), recipientId);

            Notification push = createAndSave(alerte, recipientId, CanalNotification.PUSH, title, deepLink, false);
            sendPushStub(push);

            Notification email = createAndSave(alerte, recipientId, CanalNotification.EMAIL, title, deepLink, false);
            sendEmailStub(email);
        }

        triggerN8nWebhook(alerte, title, deepLink);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> getUserNotifications(UUID userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByIdDestinataireAndLueLeIsNullOrderByEmiseLeDesc(userId, pageable)
                : notificationRepository.findByIdDestinataireOrderByEmiseLeDesc(userId, pageable);
        return PageResponse.from(page, page.getContent().stream().map(NotificationResponse::from).toList());
    }

    @Transactional
    public NotificationResponse markAsRead(UUID notificationId, UUID userId) {
        Notification notification = notificationRepository
                .findByIdNotificationAndIdDestinataire(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        Instant now = Instant.now();
        // DB constraint ck_notification_lecture requires envoyee_le IS NOT NULL when lue_le IS NOT NULL
        if (notification.getEnvoyeeLe() == null) {
            notification.setErreurEnvoi(null);
            notification.setEnvoyeeLe(now);
        }
        if (notification.getLueLe() == null) {
            notification.setLueLe(now);
        }
        return NotificationResponse.from(notificationRepository.save(notification));
    }

    private Notification createAndSave(
            Alerte alerte,
            UUID recipientId,
            CanalNotification canal,
            String title,
            String deepLink,
            boolean markSentImmediately) {
        Notification n = new Notification();
        n.setCanal(canal);
        n.setTitreNotification(title.length() > 150 ? title.substring(0, 150) : title);
        n.setMessageNotification(alerte.getMessageAlerte());
        n.setLienProfond(deepLink);
        n.setEmiseLe(Instant.now());
        if (markSentImmediately) {
            n.setEnvoyeeLe(Instant.now());
        }
        n.setIdAlerte(alerte.getIdAlerte());
        n.setIdDestinataire(recipientId);
        return notificationRepository.save(n);
    }

    private void sendPushStub(Notification notification) {
        List<String> tokens = jdbcTemplate.queryForList(
                "SELECT jeton_push FROM queenbee.appareil WHERE id_utilisateur = ? AND jeton_push IS NOT NULL AND session_revoquee_le IS NULL",
                String.class,
                notification.getIdDestinataire()
        );
        if (tokens.isEmpty() || fcmEndpointUrl == null || fcmEndpointUrl.isBlank()) {
            notification.setEnvoyeeLe(Instant.now());
            notificationRepository.save(notification);
            return;
        }
        postStub(fcmEndpointUrl, Map.of(
                "tokens", tokens,
                "title", notification.getTitreNotification(),
                "body", notification.getMessageNotification(),
                "deepLink", notification.getLienProfond()
        ), notification);
    }

    private void sendEmailStub(Notification notification) {
        if (emailWebhookUrl == null || emailWebhookUrl.isBlank()) {
            notification.setEnvoyeeLe(Instant.now());
            notificationRepository.save(notification);
            return;
        }
        String email = jdbcTemplate.query(
                "SELECT email FROM queenbee.utilisateur WHERE id_utilisateur = ?",
                rs -> rs.next() ? rs.getString(1) : null,
                notification.getIdDestinataire()
        );
        if (email == null) {
            notification.setErreurEnvoi("Recipient email not found");
            notificationRepository.save(notification);
            return;
        }
        postStub(emailWebhookUrl, Map.of(
                "to", email,
                "subject", notification.getTitreNotification(),
                "body", notification.getMessageNotification()
        ), notification);
    }

    private void triggerN8nWebhook(Alerte alerte, String title, String deepLink) {
        if (n8nWebhookUrl == null || n8nWebhookUrl.isBlank()) {
            log.debug("n8n webhook URL not configured; skipping external dispatch for alert {}", alerte.getIdAlerte());
            return;
        }
        try {
            restClient.post()
                    .uri(n8nWebhookUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "idAlerte", alerte.getIdAlerte().toString(),
                            "typeAlerte", alerte.getTypeAlerte().name(),
                            "gravite", alerte.getGraviteAlerte().name(),
                            "idRuche", alerte.getIdRuche().toString(),
                            "titre", title,
                            "message", alerte.getMessageAlerte(),
                            "lienProfond", deepLink
                    ))
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("n8n webhook dispatch failed for alert {}: {}", alerte.getIdAlerte(), ex.getMessage());
        }
    }

    private void postStub(String url, Map<String, Object> payload, Notification notification) {
        try {
            restClient.post()
                    .uri(url)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
            notification.setEnvoyeeLe(Instant.now());
            notification.setErreurEnvoi(null);
        } catch (Exception ex) {
            log.warn("Notification {} dispatch via {} failed: {}", notification.getIdNotification(), url, ex.getMessage());
            notification.setErreurEnvoi(ex.getMessage());
        }
        notificationRepository.save(notification);
    }

    private List<UUID> resolveRecipientsForHive(UUID idRuche) {
        return jdbcTemplate.queryForList(
                """
                SELECT DISTINCT u_id FROM (
                    SELECT r.id_apiculteur AS u_id FROM queenbee.ruche r WHERE r.id_ruche = ?
                    UNION
                    SELECT c.id_utilisateur AS u_id
                    FROM queenbee.ruche r
                    JOIN queenbee.coordinateur c ON c.id_site = r.id_site
                    WHERE r.id_ruche = ?
                ) recipients
                """,
                UUID.class,
                idRuche,
                idRuche
        );
    }

    private String buildTitle(Alerte alerte) {
        return "[" + alerte.getGraviteAlerte().name() + "] " + alerte.getTypeAlerte().name();
    }
}
