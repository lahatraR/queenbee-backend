package com.queenbee.api.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.TypeRuche;

public interface TypeRucheRepository extends JpaRepository<TypeRuche, UUID> {
    Optional<TypeRuche> findByLibelleTypeRuche(String libelleTypeRuche);

    List<TypeRuche> findAllByOrderByLibelleTypeRucheAsc();
}
