package com.queenbee.api.referentiel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ParametreRepository extends JpaRepository<Parametre, UUID> {
    Optional<Parametre> findByCodeParametre(String codeParametre);

    List<Parametre> findAllByOrderByCodeParametreAsc();
}
