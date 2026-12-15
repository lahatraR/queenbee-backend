package com.queenbee.api.security;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Reserved to the manager (GESTIONNAIRE, multi-site steering: reports,
 * alert thresholds) and the administrator. Other roles get a 403.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@PreAuthorize("hasAnyRole('GESTIONNAIRE','ADMINISTRATEUR')")
public @interface ManagerOrAdmin {
}
