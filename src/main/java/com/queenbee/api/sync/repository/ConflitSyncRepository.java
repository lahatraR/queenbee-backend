package com.queenbee.api.sync.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import com.queenbee.api.sync.entity.ConflitSync;

public interface ConflitSyncRepository extends JpaRepository<ConflitSync, UUID> {

    List<ConflitSync> findByIdSynchronisation(UUID idSynchronisation);

    Page<ConflitSync> findByResolutionIsNull(Pageable pageable);
}
