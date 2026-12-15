package com.queenbee.api.analytics.service;

import com.queenbee.api.analytics.dto.KpiSummaryResponse;
import com.queenbee.api.analytics.dto.SiteComparisonResponse;
import com.queenbee.api.analytics.dto.SiteMapPointResponse;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Analytics service querying operational KPIs, site comparisons, and PostGIS map markers
 * scoped by the user's {@link PerimetreService} perimeter.
 */
@Service
public class AnalyticsService {

    private final JdbcTemplate jdbcTemplate;
    private final PerimetreService perimetreService;

    public AnalyticsService(JdbcTemplate jdbcTemplate, PerimetreService perimetreService) {
        this.jdbcTemplate = jdbcTemplate;
        this.perimetreService = perimetreService;
    }

    @Transactional(readOnly = true)
    public KpiSummaryResponse getKpis(UUID userId, Role role, UUID siteId) {
        Set<UUID> siteFilter = resolveSiteFilter(userId, role, siteId);
        if (siteFilter != null && siteFilter.isEmpty()) {
            return new KpiSummaryResponse(0, 0, 0, 0, BigDecimal.ZERO, 0, null, 0);
        }

        String siteCondition = siteFilter == null
                ? ""
                : " WHERE r.id_site IN (" + placeholders(siteFilter.size()) + ")";
        Object[] args = siteFilter == null ? new Object[0] : siteFilter.toArray();

        String sql = """
                SELECT
                    COUNT(DISTINCT r.id_ruche) AS ruches_totales,
                    COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                    COALESCE((
                        SELECT COUNT(*) FROM queenbee.alerte a
                        JOIN queenbee.ruche ar ON ar.id_ruche = a.id_ruche
                        WHERE a.cloturee_le IS NULL
                """ + (siteFilter == null ? "" : " AND ar.id_site IN (" + placeholders(siteFilter.size()) + ")") + """
                    ), 0) AS alertes_ouvertes,
                    COALESCE((
                        SELECT COUNT(*) FROM queenbee.alerte a
                        JOIN queenbee.ruche ar ON ar.id_ruche = a.id_ruche
                        WHERE a.cloturee_le IS NULL AND a.gravite_alerte = 'CRITIQUE'
                """ + (siteFilter == null ? "" : " AND ar.id_site IN (" + placeholders(siteFilter.size()) + ")") + """
                    ), 0) AS alertes_critiques,
                    COALESCE((
                        SELECT SUM(rc.quantite_kg) FROM queenbee.recolte rc
                        JOIN queenbee.ruche rr ON rr.id_ruche = rc.id_ruche
                        WHERE (rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE')
                """ + (siteFilter == null ? "" : " AND rr.id_site IN (" + placeholders(siteFilter.size()) + ")") + """
                    ), 0) AS recolte_totale_kg,
                    COALESCE((
                        SELECT COUNT(*) FROM queenbee.visite v
                        JOIN queenbee.ruche vr ON vr.id_ruche = v.id_ruche
                        WHERE v.date_realisation IS NOT NULL AND v.visite_annulee_le IS NULL
                """ + (siteFilter == null ? "" : " AND vr.id_site IN (" + placeholders(siteFilter.size()) + ")") + """
                    ), 0) AS visites_realisees,
                    (
                        SELECT ROUND(AVG(vr.score_sante), 2) FROM queenbee.v_ruche_risque vr
                        JOIN queenbee.ruche rr ON rr.id_ruche = vr.id_ruche
                """ + (siteFilter == null ? "" : " WHERE rr.id_site IN (" + placeholders(siteFilter.size()) + ")") + """
                    ) AS score_sante_moyen,
                    COUNT(DISTINCT r.id_apiculteur) AS apiculteurs_actifs
                FROM queenbee.ruche r
                """ + siteCondition;

        Object[] allArgs;
        if (siteFilter == null) {
            allArgs = new Object[0];
        } else {
            int n = args.length;
            allArgs = new Object[n * 6];
            for (int i = 0; i < 6; i++) {
                System.arraycopy(args, 0, allArgs, i * n, n);
            }
        }

        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> new KpiSummaryResponse(
                rs.getLong("ruches_totales"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getLong("alertes_critiques"),
                rs.getBigDecimal("recolte_totale_kg"),
                rs.getLong("visites_realisees"),
                rs.getBigDecimal("score_sante_moyen"),
                rs.getLong("apiculteurs_actifs")
        ), allArgs);
    }

    @Transactional(readOnly = true)
    public List<SiteComparisonResponse> getSiteComparison(UUID userId, Role role) {
        Set<UUID> siteFilter = resolveSiteFilter(userId, role, null);
        if (siteFilter != null && siteFilter.isEmpty()) {
            return List.of();
        }

        String where = siteFilter == null
                ? "WHERE s.actif_site = true"
                : "WHERE s.actif_site = true AND s.id_site IN (" + placeholders(siteFilter.size()) + ")";
        Object[] args = siteFilter == null ? new Object[0] : siteFilter.toArray();

        String sql = """
                SELECT s.id_site, s.code_site, s.nom_site, p.code_iso AS code_pays,
                       COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                       COUNT(DISTINCT a.id_alerte) FILTER (WHERE a.cloturee_le IS NULL) AS alertes_ouvertes,
                       COALESCE(SUM(rc.quantite_kg) FILTER (WHERE rc.decision_recolte IS NULL OR rc.decision_recolte <> 'REJETEE'), 0) AS recolte_totale_kg,
                       ROUND(AVG(vrr.score_sante), 2) AS score_sante_moyen
                FROM queenbee.site s
                JOIN queenbee.pays p ON p.id_pays = s.id_pays
                LEFT JOIN queenbee.ruche r ON r.id_site = s.id_site
                LEFT JOIN queenbee.alerte a ON a.id_ruche = r.id_ruche
                LEFT JOIN queenbee.recolte rc ON rc.id_ruche = r.id_ruche
                LEFT JOIN queenbee.v_ruche_risque vrr ON vrr.id_ruche = r.id_ruche
                """ + where + "\n" + """
                GROUP BY s.id_site, s.code_site, s.nom_site, p.code_iso
                ORDER BY s.code_site
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new SiteComparisonResponse(
                rs.getObject("id_site", UUID.class),
                rs.getString("code_site"),
                rs.getString("nom_site"),
                rs.getString("code_pays"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getBigDecimal("recolte_totale_kg"),
                rs.getBigDecimal("score_sante_moyen")
        ), args);
    }

    @Transactional(readOnly = true)
    public List<SiteMapPointResponse> getMapPoints(UUID userId, Role role) {
        Set<UUID> siteFilter = resolveSiteFilter(userId, role, null);
        if (siteFilter != null && siteFilter.isEmpty()) {
            return List.of();
        }

        String where = siteFilter == null
                ? "WHERE s.actif_site = true"
                : "WHERE s.actif_site = true AND s.id_site IN (" + placeholders(siteFilter.size()) + ")";
        Object[] args = siteFilter == null ? new Object[0] : siteFilter.toArray();

        String sql = """
                SELECT s.id_site, s.code_site, s.nom_site, s.profil_climatique::text AS profil_climatique,
                       public.ST_X(s.localisation_site::public.geometry) AS longitude,
                       public.ST_Y(s.localisation_site::public.geometry) AS latitude,
                       COUNT(DISTINCT r.id_ruche) FILTER (WHERE r.statut_ruche = 'ACTIVE') AS ruches_actives,
                       COUNT(DISTINCT a.id_alerte) FILTER (WHERE a.cloturee_le IS NULL) AS alertes_ouvertes,
                       ROUND(AVG(vrr.score_sante), 2) AS score_sante_moyen
                FROM queenbee.site s
                LEFT JOIN queenbee.ruche r ON r.id_site = s.id_site
                LEFT JOIN queenbee.alerte a ON a.id_ruche = r.id_ruche
                LEFT JOIN queenbee.v_ruche_risque vrr ON vrr.id_ruche = r.id_ruche
                """ + where + "\n" + """
                GROUP BY s.id_site, s.code_site, s.nom_site, s.profil_climatique, s.localisation_site
                ORDER BY s.code_site
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> new SiteMapPointResponse(
                rs.getObject("id_site", UUID.class),
                rs.getString("code_site"),
                rs.getString("nom_site"),
                rs.getString("profil_climatique"),
                rs.getDouble("longitude"),
                rs.getDouble("latitude"),
                rs.getLong("ruches_actives"),
                rs.getLong("alertes_ouvertes"),
                rs.getBigDecimal("score_sante_moyen")
        ), args);
    }

    private Set<UUID> resolveSiteFilter(UUID userId, Role role, UUID requestedSiteId) {
        if (requestedSiteId != null) {
            perimetreService.assertCanAccessSite(userId, role, requestedSiteId);
            return Set.of(requestedSiteId);
        }
        if (perimetreService.hasGlobalAccess(role)) {
            return null;
        }
        return perimetreService.getAccessibleSiteIds(userId, role);
    }

    private String placeholders(int count) {
        return String.join(",", java.util.Collections.nCopies(count, "?"));
    }
}
