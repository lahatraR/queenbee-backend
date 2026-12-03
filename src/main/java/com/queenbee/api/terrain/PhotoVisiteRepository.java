package com.queenbee.api.terrain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PhotoVisiteRepository extends JpaRepository<PhotoVisite, UUID> {

    List<PhotoVisite> findByIdVisite(UUID idVisite);
}
