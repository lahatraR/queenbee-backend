package com.queenbee.api.analytics.service;

import com.queenbee.api.analytics.dto.KpiSummaryResponse;
import com.queenbee.api.analytics.dto.SiteComparisonResponse;
import com.queenbee.api.analytics.dto.SiteMapPointResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Analytics service querying operational KPIs, site comparisons, and PostGIS map markers
 * scoped by the user's {@link PerimetreService} perimeter.
 *
 * <p>Every query is a constant SQL text. The perimeter is applied with the condition
 * {@code (:allSites OR <alias>.id_site IN (:siteIds))}: managers and administrators see
 * all sites ({@code allSites = true}), coordinators only the sites in {@code siteIds}.
 */
@Service
public class AnalyticsService {

    private static final String KPI_SQL = """
            SELECT
                COUNT(DISTINCT r.id_ruche) AS ruches_totales,
                COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                (
                    SELECT COUNT(*) FROM queenbee.alerte a
                    JOIN queenbee.ruche ar ON ar.id_ruche = a.id_ruche
                    WHERE a.cloturee_le IS NULL
                      AND (:allSites OR ar.id_site IN (:siteIds))
                ) AS alertes_ouvertes,
                (
                    SELECT COUNT(*) FROM queenbee.alerte a
                    JOIN queenbee.ruche ar ON ar.id_ruche = a.id_ruche
                    WHERE a.cloturee_le IS NULL AND a.gravite_alerte = 'CRITIQUE'
                      AND (:allSites OR ar.id_site IN (:siteIds))
                ) AS alertes_critiques,
                (
                    SELECT COALESCE(SUM(rc.quantite_kg), 0) FROM queenbee.recolte rc
                    JOIN queenbee.ruche rr ON rr.id_ruche = rc.id_ruche
                    WHERE (rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE')
                      AND (:allSites OR rr.id_site IN (:siteIds))
                ) AS recolte_totale_kg,
                (
                    SELECT COUNT(*) FROM queenbee.visite v
                    JOIN queenbee.ruche vr ON vr.id_ruche = v.id_ruche
                    WHERE v.date_realisation IS NOT NULL AND v.visite_annulee_le IS NULL
                      AND (:allSites OR vr.id_site IN (:siteIds))
                ) AS visites_realisees,
                (
                    SELECT ROUND(AVG(risk.score_sante), 2) FROM queenbee.v_ruche_risque risk
                    JOIN queenbee.ruche rr ON rr.id_ruche = risk.id_ruche
                    WHERE (:allSites OR rr.id_site IN (:siteIds))
                ) AS score_sante_moyen,
                COUNT(DISTINCT r.id_apiculteur) AS apiculteurs_actifs
            FROM queenbee.ruche r
            WHERE (:allSites OR r.id_site IN (:siteIds))
            """;

    private static final String SITE_COMPARISON_SQL = """
            SELECT s.id_site, s.code_site, s.nom_site, p.code_iso AS code_pays,
                   COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                   COUNT(DISTINCT a.id_alerte) FILTER (WHERE a.cloturee_le IS NULL) AS alertes_ouvertes,
                   COALESCE(SUM(rc.quantite_kg) FILTER (
                       WHERE rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE'), 0) AS recolte_totale_kg,
                   ROUND(AVG(risk.score_sante), 2) AS score_sante_moyen
            FROM queenbee.site s
            JOIN queenbee.pays p ON p.id_pays = s.id_pays
            LEFT JOIN queenbee.ruche r ON r.id_site = s.id_site
            LEFT JOIN queenbee.alerte a ON a.id_ruche = r.id_ruche
            LEFT JOIN queenbee.recolte rc ON rc.id_ruche = r.id_ruche
            LEFT JOIN queenbee.v_ruche_risque risk ON risk.id_ruche = r.id_ruche
            WHERE s.actif_site = true
              AND (:allSites OR s.id_site IN (:siteIds))
            GROUP BY s.id_site, s.code_site, s.nom_site, p.code_iso
            ORDER BY s.code_site
            """;

    private static final String MAP_POINTS_SQL = """
            SELECT s.id_site, s.code_site, s.nom_site, s.profil_climatique::text AS profil_climatique,
                   public.ST_X(s.localisation_site::public.geometry) AS longitude,
                   public.ST_Y(s.localisation_site::public.geometry) AS latitude,
                   COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                   COUNT(DISTINCT a.id_alerte) FILTER (WHERE a.cloturee_le IS NULL) AS alertes_ouvertes,
                   ROUND(AVG(risk.score_sante), 2) AS score_sante_moyen
            FROM queenbee.site s
            LEFT JOIN queenbee.ruche r ON r.id_site = s.id_site
            LEFT JOIN queenbee.alerte a ON a.id_ruche = r.id_ruche
            LEFT JOIN queenbee.v_ruche_risque risk ON risk.id_ruche = r.id_ruche
            WHERE s.actif_site = true
              AND (:allSites OR s.id_site IN (:siteIds))
            GROUP BY s.id_site, s.code_site, s.nom_site, s.profil_climatique, s.localisation_site
            ORDER BY s.code_site
            """;

    /** Placeholder for {@code :siteIds} when all sites are visible: SQL forbids an empty IN list. */
    private static final UUID NO_SITE = new UUID(0L, 0L);

    private final NamedParameterJdbcTemplate jdbc;
    private final PerimetreService perimetreService;

    public AnalyticsService(NamedParameterJdbcTemplate jdbc, PerimetreService perimetreService) {
        this.jdbc = jdbc;
        this.perimetreService = perimetreService;
    }

    @Transactional(readOnly = true)
    public KpiSummaryResponse getKpis(UUID userId, Role role, UUID siteId) {
        SiteScope scope = resolveScope(userId, role, siteId);
        if (scope.isEmpty()) {
            return new KpiSummaryResponse(0, 0, 0, 0, BigDecimal.ZERO, 0, null, 0);
        }
        return jdbc.queryForObject(KPI_SQL, scope.parameters(), (rs, rowNum) -> new KpiSummaryResponse(
                rs.getLong("ruches_totales"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getLong("alertes_critiques"),
                rs.getBigDecimal("recolte_totale_kg"),
                rs.getLong("visites_realisees"),
                rs.getBigDecimal("score_sante_moyen"),
                rs.getLong("apiculteurs_actifs")
        ));
    }

    @Transactional(readOnly = true)
    public List<SiteComparisonResponse> getSiteComparison(UUID userId, Role role) {
        SiteScope scope = resolveScope(userId, role, null);
        if (scope.isEmpty()) {
            return List.of();
        }
        return jdbc.query(SITE_COMPARISON_SQL, scope.parameters(), (rs, rowNum) -> new SiteComparisonResponse(
                rs.getObject("id_site", UUID.class),
                rs.getString("code_site"),
                rs.getString("nom_site"),
                rs.getString("code_pays"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getBigDecimal("recolte_totale_kg"),
                rs.getBigDecimal("score_sante_moyen")
        ));
    }

    @Transactional(readOnly = true)
    public List<SiteMapPointResponse> getMapPoints(UUID userId, Role role) {
        SiteScope scope = resolveScope(userId, role, null);
        if (scope.isEmpty()) {
            return List.of();
        }
        return jdbc.query(MAP_POINTS_SQL, scope.parameters(), (rs, rowNum) -> new SiteMapPointResponse(
                rs.getObject("id_site", UUID.class),
                rs.getString("code_site"),
                rs.getString("nom_site"),
                rs.getString("profil_climatique"),
                rs.getDouble("longitude"),
                rs.getDouble("latitude"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getBigDecimal("score_sante_moyen")
        ));
    }

    /**
     * The sites a query may read: one requested site (checked against the perimeter),
     * every site for global roles, or the coordinator's own sites.
     */
    private SiteScope resolveScope(UUID userId, Role role, UUID requestedSiteId) {
        if (requestedSiteId != null) {
            perimetreService.assertCanAccessSite(userId, role, requestedSiteId);
            return SiteScope.of(Set.of(requestedSiteId));
        }
        if (perimetreService.hasGlobalAccess(role)) {
            return SiteScope.ALL;
        }
        return SiteScope.of(perimetreService.getAccessibleSiteIds(userId, role));
    }

    private record SiteScope(boolean allSites, Set<UUID> siteIds) {

        static final SiteScope ALL = new SiteScope(true, Set.of());

        static SiteScope of(Set<UUID> siteIds) {
            return new SiteScope(false, siteIds);
        }

        /** A coordinator without any site sees nothing, so no query is needed. */
        boolean isEmpty() {
            return !allSites && siteIds.isEmpty();
        }

        MapSqlParameterSource parameters() {
            return new MapSqlParameterSource()
                    .addValue("allSites", allSites)
                    .addValue("siteIds", siteIds.isEmpty() ? List.of(NO_SITE) : siteIds);
        }
    }
}
