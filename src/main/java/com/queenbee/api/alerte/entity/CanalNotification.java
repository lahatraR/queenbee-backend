package com.queenbee.api.alerte.entity;

/**
 * Notification delivery channels matching PostgreSQL enum {@code queenbee.e_canal}.
 */
public enum CanalNotification {
    PUSH,
    EMAIL,
    IN_APP
}
