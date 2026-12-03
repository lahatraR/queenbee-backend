package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.Environnement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EnvironnementRepository extends JpaRepository<Environnement, UUID> {
}
