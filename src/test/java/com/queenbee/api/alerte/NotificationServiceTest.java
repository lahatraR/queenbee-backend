package com.queenbee.api.alerte;

import com.queenbee.api.alerte.dto.NotificationResponse;
import com.queenbee.api.alerte.entity.CanalNotification;
import com.queenbee.api.alerte.entity.Notification;
import com.queenbee.api.alerte.repository.NotificationRepository;
import com.queenbee.api.alerte.service.NotificationService;
import com.queenbee.api.common.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private JdbcTemplate jdbcTemplate;

    private NotificationService notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationService(notificationRepository, jdbcTemplate, null, "", "", "");
    }

    @Test
    void markAsRead_setsEnvoyeeLeAndLueLe() {
        UUID notifId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        Notification n = new Notification();
        n.setIdNotification(notifId);
        n.setIdDestinataire(userId);
        n.setCanal(CanalNotification.IN_APP);
        n.setTitreNotification("Alerte");
        n.setMessageNotification("Message");
        n.setEmiseLe(Instant.now());

        when(notificationRepository.findByIdNotificationAndIdDestinataire(notifId, userId))
                .thenReturn(Optional.of(n));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse response = notificationService.markAsRead(notifId, userId);

        assertThat(response.envoyeeLe()).isNotNull();
        assertThat(response.lueLe()).isNotNull();
    }

    @Test
    void markAsRead_notOwnedByUser_throwsResourceNotFound() {
        UUID notifId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        when(notificationRepository.findByIdNotificationAndIdDestinataire(notifId, userId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> notificationService.markAsRead(notifId, userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
