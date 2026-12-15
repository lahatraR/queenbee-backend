package com.queenbee.api.admin.aspect;

import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import com.queenbee.api.auth.dto.AuthDtos.AuthResponse;
import com.queenbee.api.security.AuthenticatedUser;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Spring AOP aspect recording mutating {@code /api/v1/**} controller calls into {@code queenbee.journal_audit}.
 */
@Aspect
@Component
public class AuditAspect {

    private static final Logger log = LoggerFactory.getLogger(AuditAspect.class);

    private final JournalAuditRepository journalAuditRepository;

    public AuditAspect(JournalAuditRepository journalAuditRepository) {
        this.journalAuditRepository = journalAuditRepository;
    }

    @Pointcut("within(com.queenbee.api..controller..*) && ("
            + "@annotation(org.springframework.web.bind.annotation.PostMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PutMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.PatchMapping) || "
            + "@annotation(org.springframework.web.bind.annotation.DeleteMapping))")
    public void mutatingControllerEndpoint() {
    }

    @AfterReturning(pointcut = "mutatingControllerEndpoint()", returning = "result")
    public void logMutation(JoinPoint joinPoint, Object result) {
        try {
            HttpServletRequest request = currentRequest();
            String uri = request != null ? request.getRequestURI() : "";
            if (request != null && !uri.startsWith("/api/v1/")) {
                return;
            }

            String method = request != null ? request.getMethod() : "MUTATION";
            String controllerName = joinPoint.getTarget().getClass().getSimpleName();
            String methodName = joinPoint.getSignature().getName();

            JournalAudit entry = new JournalAudit();
            entry.setAction(truncate(method + ":" + methodName, 60));
            entry.setTypeObjetAudit(truncate(controllerName.replace("Controller", ""), 60));
            entry.setIdObjetAudit(extractObjectId(joinPoint.getArgs()));
            entry.setIdUtilisateur(extractUserId(result));
            entry.setAdresseIp(extractIp(request));
            entry.setHorodatageAudit(Instant.now());

            Map<String, Object> details = new LinkedHashMap<>();
            details.put("method", method);
            details.put("uri", uri);
            details.put("handler", controllerName + "." + methodName);
            entry.setDetailsAudit(details);

            journalAuditRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Failed to record audit entry for {}: {}", joinPoint.getSignature().toShortString(), ex.getMessage());
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    /**
     * The user placed in the security context by the JWT filter. Login calls are anonymous by
     * nature: when one opens a session, it is attributed to the user it signs in, so that the
     * login shows up in that user's history. A password step still waiting for MFA is not.
     */
    private UUID extractUserId(Object result) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user.id();
        }
        if (result instanceof ResponseEntity<?> response
                && response.getBody() instanceof AuthResponse session
                && session.accessToken() != null
                && session.user() != null) {
            return session.user().id();
        }
        return null;
    }

    private String extractObjectId(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof UUID uuid) {
                return uuid.toString();
            }
        }
        return null;
    }

    /**
     * The client address as resolved by Tomcat. Behind a reverse proxy, Tomcat replaces it
     * with the X-Forwarded-For value only when the proxy is a trusted internal address
     * ({@code server.forward-headers-strategy: native}); the raw header is never read here,
     * because any client can set it.
     */
    private InetAddress extractIp(HttpServletRequest request) {
        if (request == null || request.getRemoteAddr() == null) {
            return null;
        }
        try {
            // getRemoteAddr() is a literal IP address, so no DNS lookup happens.
            return InetAddress.getByName(request.getRemoteAddr());
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
