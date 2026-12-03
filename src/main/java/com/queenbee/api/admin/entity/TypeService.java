package com.queenbee.api.admin.entity;

/**
 * Service types matching PostgreSQL enum {@code queenbee.e_type_service}.
 */
public enum TypeService {
    API,
    SYNCHRONISATION,
    SIMULATEUR,
    CACHE_EDGE,
    MONITORING
}
