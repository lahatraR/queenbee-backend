package com.queenbee.api.sync;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ConflitSyncRepository extends JpaRepository<ConflitSync, UUID> {

    List<ConflitSync> findByIdSynchronisation(UUID idSynchronisation);

    Page<ConflitSync> findByResolutionIsNull(Pageable pageable);
}
