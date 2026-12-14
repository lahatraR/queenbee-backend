package com.queenbee.api.sync.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;
import com.queenbee.api.sync.entity.Synchronisation;

public interface SynchronisationRepository extends JpaRepository<Synchronisation, UUID> {
}
