package com.queenbee.api.rapport.repository;

import com.queenbee.api.rapport.entity.RapportImpact;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface RapportImpactRepository extends JpaRepository<RapportImpact, UUID> {
}
