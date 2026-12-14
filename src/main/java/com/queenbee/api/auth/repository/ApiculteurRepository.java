package com.queenbee.api.auth.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import com.queenbee.api.auth.entity.Apiculteur;

public interface ApiculteurRepository extends JpaRepository<Apiculteur, UUID> {
}
