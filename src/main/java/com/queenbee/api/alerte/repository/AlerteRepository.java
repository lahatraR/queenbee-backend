package com.queenbee.api.alerte.repository;

import com.queenbee.api.alerte.entity.Alerte;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

public interface AlerteRepository extends JpaRepository<Alerte, UUID>, JpaSpecificationExecutor<Alerte> {
}
