package com.queenbee.api.security;

import com.queenbee.api.common.Role;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.util.UUID;

/**
 * Reads the authenticated QueenBee user placed in the security context by {@link JwtAuthenticationFilter}.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static AuthenticatedUser from(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new AccessDeniedException("Authentication required");
    }

    public static UUID id(Authentication authentication) {
        return from(authentication).id();
    }

    public static Role role(Authentication authentication) {
        return from(authentication).role();
    }
}
