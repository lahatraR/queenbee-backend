package com.queenbee.api.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.Pays;

public interface PaysRepository extends JpaRepository<Pays, UUID> {
    Optional<Pays> findByCodeIso(String codeIso);
}
