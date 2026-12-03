package com.queenbee.api.auth;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ApiculteurRepository extends JpaRepository<Apiculteur, UUID> {
}
