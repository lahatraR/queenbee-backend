package com.queenbee.api.admin;

import com.queenbee.api.admin.aspect.AuditAspect;
import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.common.Role;
import com.queenbee.api.security.AuthenticatedUser;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditAspectTest {

    @Mock
    private JournalAuditRepository journalAuditRepository;

    @InjectMocks
    private AuditAspect auditAspect;

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @Test
    void logMutation_recordsV1MutationWithUserAndIp() {
        UUID userId = UUID.randomUUID();
        UUID targetId = UUID.randomUUID();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new AuthenticatedUser(userId, Role.COORDINATEUR, "coord@queenbee.org", true, true), null, List.of())
        );

        MockHttpServletRequest request = new MockHttpServletRequest("PATCH", "/api/v1/alertes/" + targetId);
        request.setRemoteAddr("10.0.0.15");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        JoinPoint jp = mock(JoinPoint.class);
        Signature sig = mock(Signature.class);
        when(jp.getTarget()).thenReturn(new DummyAlerteController());
        when(jp.getSignature()).thenReturn(sig);
        when(sig.getName()).thenReturn("updateAlerte");
        when(jp.getArgs()).thenReturn(new Object[]{targetId});

        auditAspect.logMutation(jp, null);

        ArgumentCaptor<JournalAudit> captor = ArgumentCaptor.forClass(JournalAudit.class);
        verify(journalAuditRepository).save(captor.capture());

        JournalAudit saved = captor.getValue();
        assertThat(saved.getAction()).isEqualTo("PATCH:updateAlerte");
        assertThat(saved.getTypeObjetAudit()).isEqualTo("DummyAlerte");
        assertThat(saved.getIdObjetAudit()).isEqualTo(targetId.toString());
        assertThat(saved.getIdUtilisateur()).isEqualTo(userId);
        assertThat(saved.getAdresseIp().getHostAddress()).isEqualTo("10.0.0.15");
    }

    @Test
    void logMutation_ignoresClientSuppliedForwardedHeader() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/ruches");
        request.setRemoteAddr("198.51.100.20");
        request.addHeader("X-Forwarded-For", "203.0.113.7");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        JoinPoint jp = mock(JoinPoint.class);
        Signature sig = mock(Signature.class);
        when(jp.getTarget()).thenReturn(new DummyAlerteController());
        when(jp.getSignature()).thenReturn(sig);
        when(sig.getName()).thenReturn("createRuche");

        auditAspect.logMutation(jp, null);

        ArgumentCaptor<JournalAudit> captor = ArgumentCaptor.forClass(JournalAudit.class);
        verify(journalAuditRepository).save(captor.capture());
        assertThat(captor.getValue().getAdresseIp().getHostAddress()).isEqualTo("198.51.100.20");
    }

    @Test
    void logMutation_skipsNonApiV1Requests() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/actuator/refresh");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        JoinPoint jp = mock(JoinPoint.class);
        auditAspect.logMutation(jp, null);

        verify(journalAuditRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private static class DummyAlerteController {
    }
}
