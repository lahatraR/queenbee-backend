package com.queenbee.api.referentiel.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import com.queenbee.api.referentiel.dto.CooperativeResponse;
import com.queenbee.api.referentiel.dto.ParametreResponse;
import com.queenbee.api.referentiel.dto.SiteResponse;
import com.queenbee.api.referentiel.dto.TypeRucheResponse;
import com.queenbee.api.referentiel.entity.Cooperative;
import com.queenbee.api.referentiel.entity.Site;
import com.queenbee.api.referentiel.repository.CooperativeRepository;
import com.queenbee.api.referentiel.repository.ParametreRepository;
import com.queenbee.api.referentiel.repository.SiteRepository;
import com.queenbee.api.referentiel.repository.TypeRucheRepository;

@Service
@Transactional(readOnly = true)
public class ReferentielService {

    private final SiteRepository siteRepository;
    private final CooperativeRepository cooperativeRepository;
    private final TypeRucheRepository typeRucheRepository;
    private final ParametreRepository parametreRepository;

    public ReferentielService(SiteRepository siteRepository,
                              CooperativeRepository cooperativeRepository,
                              TypeRucheRepository typeRucheRepository,
                              ParametreRepository parametreRepository) {
        this.siteRepository = siteRepository;
        this.cooperativeRepository = cooperativeRepository;
        this.typeRucheRepository = typeRucheRepository;
        this.parametreRepository = parametreRepository;
    }

    public List<SiteResponse> listSites(Boolean actif) {
        List<Site> sites = Boolean.TRUE.equals(actif)
                ? siteRepository.findByActifSiteTrueOrderByNomSiteAsc()
                : siteRepository.findAllByOrderByNomSiteAsc();
        return sites.stream().map(SiteResponse::from).toList();
    }

    public List<CooperativeResponse> listCooperatives(Boolean actif) {
        List<Cooperative> cooperatives = Boolean.TRUE.equals(actif)
                ? cooperativeRepository.findByActifCooperativeTrueOrderByNomCooperativeAsc()
                : cooperativeRepository.findAllByOrderByNomCooperativeAsc();
        return cooperatives.stream().map(CooperativeResponse::from).toList();
    }

    public List<TypeRucheResponse> listTypesRuches() {
        return typeRucheRepository.findAllByOrderByLibelleTypeRucheAsc()
                .stream()
                .map(TypeRucheResponse::from)
                .toList();
    }

    public List<ParametreResponse> listParametres() {
        return parametreRepository.findAllByOrderByCodeParametreAsc()
                .stream()
                .map(ParametreResponse::from)
                .toList();
    }
}
