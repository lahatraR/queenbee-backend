package com.queenbee.api.admin.repository;

import com.queenbee.api.admin.entity.Deploiement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DeploiementRepository extends JpaRepository<Deploiement, UUID> {

    List<Deploiement> findTop20ByOrderByDebutDeploiementDesc();
}
