package com.queenbee.api.referentiel;

import com.queenbee.api.common.GeoUtils;

import java.util.UUID;

public record SiteResponse(
        UUID idSite,
        String codeSite,
        String nomSite,
        String region,
        Double longitude,
        Double latitude,
        Integer altitudeM,
        ProfilClimatique profilClimatique,
        boolean actifSite,
        UUID idPays
) {
    public static SiteResponse from(Site site) {
        return new SiteResponse(
                site.getIdSite(),
                site.getCodeSite(),
                site.getNomSite(),
                site.getRegion(),
                GeoUtils.getLongitude(site.getLocalisationSite()),
                GeoUtils.getLatitude(site.getLocalisationSite()),
                site.getAltitudeM(),
                site.getProfilClimatique(),
                site.isActifSite(),
                site.getIdPays()
        );
    }
}
