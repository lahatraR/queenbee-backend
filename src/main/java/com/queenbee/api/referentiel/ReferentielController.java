package com.queenbee.api.referentiel;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class ReferentielController {

    private final ReferentielService referentielService;

    public ReferentielController(ReferentielService referentielService) {
        this.referentielService = referentielService;
    }

    @GetMapping("/sites")
    public List<SiteResponse> listSites(@RequestParam(required = false) Boolean actif) {
        return referentielService.listSites(actif);
    }

    @GetMapping("/cooperatives")
    public List<CooperativeResponse> listCooperatives(@RequestParam(required = false) Boolean actif) {
        return referentielService.listCooperatives(actif);
    }

    @GetMapping("/types-ruches")
    public List<TypeRucheResponse> listTypesRuches() {
        return referentielService.listTypesRuches();
    }

    @GetMapping("/parametres")
    public List<ParametreResponse> listParametres() {
        return referentielService.listParametres();
    }
}
