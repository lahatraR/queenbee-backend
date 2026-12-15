package com.queenbee.api.terrain.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;
import com.queenbee.api.terrain.entity.PhotoVisite;

public interface PhotoVisiteRepository extends JpaRepository<PhotoVisite, UUID> {

    List<PhotoVisite> findByIdVisite(UUID idVisite);
}
