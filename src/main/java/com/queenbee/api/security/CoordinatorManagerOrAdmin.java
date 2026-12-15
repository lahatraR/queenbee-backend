package com.queenbee.api.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reserved to the supervising roles: coordinator (limited to their site by
 * {@code PerimetreService}), manager and administrator. Beekeepers get a 403.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasAnyRole('COORDINATEUR','GESTIONNAIRE','ADMINISTRATEUR')")
public @interface CoordinatorManagerOrAdmin {
}
