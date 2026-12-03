package com.queenbee.api.alerte.repository;

import com.queenbee.api.alerte.entity.SeuilAlerte;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SeuilAlerteRepository extends JpaRepository<SeuilAlerte, UUID> {

    List<SeuilAlerte> findByIdSite(UUID idSite);

    Optional<SeuilAlerte> findByIdTypeRucheAndIdSiteAndIdParametre(
            UUID idTypeRuche, UUID idSite, UUID idParametre);
}
