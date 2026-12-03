package com.queenbee.api.referentiel;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SiteRepository extends JpaRepository<Site, UUID> {
    Optional<Site> findByCodeSite(String codeSite);

    List<Site> findByActifSiteTrueOrderByNomSiteAsc();

    List<Site> findAllByOrderByNomSiteAsc();

    List<Site> findByIdSiteInOrderByNomSiteAsc(Collection<UUID> ids);
}
