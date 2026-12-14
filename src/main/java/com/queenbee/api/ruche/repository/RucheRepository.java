package com.queenbee.api.ruche.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.ruche.entity.Ruche;

public interface RucheRepository extends JpaRepository<Ruche, UUID> {
    Optional<Ruche> findByCodeRuche(String codeRuche);

    boolean existsByCodeRuche(String codeRuche);

    Page<Ruche> findByIdSiteIn(Collection<UUID> siteIds, Pageable pageable);

    Page<Ruche> findByIdSite(UUID siteId, Pageable pageable);

    Page<Ruche> findByIdApiculteur(UUID idApiculteur, Pageable pageable);
}
