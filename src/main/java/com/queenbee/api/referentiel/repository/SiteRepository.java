package com.queenbee.api.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import com.queenbee.api.referentiel.entity.Site;

public interface SiteRepository extends JpaRepository<Site, UUID> {
    Optional<Site> findByCodeSite(String codeSite);

    List<Site> findByActifSiteTrueOrderByNomSiteAsc();

    List<Site> findAllByOrderByNomSiteAsc();

    List<Site> findByIdSiteInOrderByNomSiteAsc(Collection<UUID> ids);
}
