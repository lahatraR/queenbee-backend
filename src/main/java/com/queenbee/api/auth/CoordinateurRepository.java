package com.queenbee.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CoordinateurRepository extends JpaRepository<Coordinateur, UUID> {
}
