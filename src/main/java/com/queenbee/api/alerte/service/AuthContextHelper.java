package com.queenbee.api.alerte.service;

import com.queenbee.api.common.Role;
import com.queenbee.api.security.AuthenticatedUser;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Resolves the authenticated user's ID and {@link Role} from Spring Security's context
 * without coupling to a specific {@code UserDetails} implementation.
 */
@Component
public class AuthContextHelper {

    private final JdbcTemplate jdbcTemplate;

    public AuthContextHelper(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public UUID currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof AuthenticatedUser user) {
            return user.id();
        }
        if (principal instanceof UUID uuid) {
            return uuid;
        }
        String name = auth.getName();
        try {
            return UUID.fromString(name);
        } catch (IllegalArgumentException ignored) {
            UUID resolved = jdbcTemplate.query(
                    "SELECT id_utilisateur FROM queenbee.utilisateur WHERE email = ?",
                    rs -> rs.next() ? rs.getObject(1, UUID.class) : null,
                    name.toLowerCase()
            );
            if (resolved == null) {
                throw new AccessDeniedException("Unable to resolve authenticated user: " + name);
            }
            return resolved;
        }
    }

    public Role currentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication required");
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            String raw = authority.getAuthority();
            if (raw != null && raw.startsWith("ROLE_")) {
                try {
                    return Role.valueOf(raw.substring(5));
                } catch (IllegalArgumentException ignored) {
                    // continue checking
                }
            }
        }
        throw new AccessDeniedException("No valid QueenBee role in security context");
    }
}
