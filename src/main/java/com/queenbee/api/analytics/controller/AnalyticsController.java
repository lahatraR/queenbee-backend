package com.queenbee.api.analytics.controller;

import com.queenbee.api.analytics.dto.KpiSummaryResponse;
import com.queenbee.api.analytics.dto.SiteComparisonResponse;
import com.queenbee.api.analytics.dto.SiteMapPointResponse;
import com.queenbee.api.analytics.service.AnalyticsService;
import com.queenbee.api.security.AuthenticatedUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Dashboards for the coordinator (own site, CDC UC-C01), the manager (all sites,
 * CDC UC-G01) and the administrator. Data is scoped by {@code PerimetreService}.
 */
@RestController
@RequestMapping("/api/v1/analytics")
@PreAuthorize("hasAnyRole('COORDINATEUR','GESTIONNAIRE','ADMINISTRATEUR')")
@Tag(name = "Analytics", description = "Operational KPIs, site comparisons, and GIS map data")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/kpis")
    @Operation(summary = "Get aggregated KPIs within user's perimeter")
    public KpiSummaryResponse getKpis(@AuthenticationPrincipal AuthenticatedUser user, @RequestParam(required = false) UUID siteId) {
        return analyticsService.getKpis(
                user.id(),
                user.role(),
                siteId
        );
    }

    @GetMapping("/comparaison")
    @Operation(summary = "Compare sites by active hives, alerts, yield, and health score")
    public List<SiteComparisonResponse> getComparaison(@AuthenticationPrincipal AuthenticatedUser user) {
        return analyticsService.getSiteComparison(
                user.id(),
                user.role()
        );
    }

    @GetMapping("/carte")
    @Operation(summary = "Get GIS coordinates and live metrics for map visualization")
    public List<SiteMapPointResponse> getCarte(@AuthenticationPrincipal AuthenticatedUser user) {
        return analyticsService.getMapPoints(
                user.id(),
                user.role()
        );
    }
}
