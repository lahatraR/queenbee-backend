package com.queenbee.api.auth;

import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.auth.controller.AuthController;
import com.queenbee.api.auth.controller.MoiController;
import com.queenbee.api.auth.service.ActivityService;
import com.queenbee.api.auth.service.TypeActivite;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTest {

    @Mock
    private JournalAuditRepository journalAuditRepository;

    @InjectMocks
    private ActivityService activityService;

    @Test
    void readsOnlyTheUsersOwnEntriesWithABoundedPageSize() {
        UUID userId = UUID.randomUUID();
        when(journalAuditRepository.findByIdUtilisateurAndActionNotInOrderByHorodatageAuditDesc(
                eq(userId), any(), any())).thenReturn(Page.empty());

        activityService.history(userId, -3, 10_000);

        verify(journalAuditRepository).findByIdUtilisateurAndActionNotInOrderByHorodatageAuditDesc(
                userId, TypeActivite.HIDDEN_ACTIONS, PageRequest.of(0, 100));
    }

    @Test
    void mapsAuditActionsToActivityTypes() {
        assertThat(TypeActivite.fromAuditAction("POST:login")).isEqualTo(TypeActivite.CONNEXION);
        assertThat(TypeActivite.fromAuditAction("POST:verifyMfa")).isEqualTo(TypeActivite.CONNEXION);
        assertThat(TypeActivite.fromAuditAction("PUT:updateProfile")).isEqualTo(TypeActivite.MODIFICATION_PROFIL);
        assertThat(TypeActivite.fromAuditAction("POST:createRuche")).isEqualTo(TypeActivite.AUTRE);
    }

    /** The audit stores controller method names: renaming one must not silently break the history. */
    @Test
    void theAuditActionNamesStillMatchTheControllerMethods() {
        assertThat(methodNames(AuthController.class)).contains("login", "verifyMfa", "refresh", "logout");
        assertThat(methodNames(MoiController.class)).contains("updateProfile");
    }

    private static java.util.List<String> methodNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredMethods()).map(Method::getName).toList();
    }
}
