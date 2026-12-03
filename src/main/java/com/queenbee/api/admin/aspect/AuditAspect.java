package com.queenbee.api.admin.aspect;

import com.queenbee.api.admin.entity.JournalAudit;
import com.queenbee.api.admin.repository.JournalAuditRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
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
            entry.setIdUtilisateur(extractUserId());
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

    private UUID extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        if (auth.getPrincipal() instanceof UUID uuid) {
            return uuid;
        }
        try {
            return UUID.fromString(auth.getName());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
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

    private InetAddress extractIp(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        String ip = (forwarded != null && !forwarded.isBlank())
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr();
        if (ip == null || ip.isBlank()) {
            return null;
        }
        try {
            return InetAddress.getByName(ip);
        } catch (Exception ignored) {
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
