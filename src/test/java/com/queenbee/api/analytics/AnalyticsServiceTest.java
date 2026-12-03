package com.queenbee.api.analytics;

import com.queenbee.api.analytics.dto.KpiSummaryResponse;
import com.queenbee.api.analytics.dto.SiteComparisonResponse;
import com.queenbee.api.analytics.service.AnalyticsService;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;
    @Mock
    private PerimetreService perimetreService;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void getKpis_whenCoordinatorHasNoAccessibleSites_returnsZeroedKpisWithoutQuery() {
        UUID userId = UUID.randomUUID();
        when(perimetreService.hasGlobalAccess(Role.COORDINATEUR)).thenReturn(false);
        when(perimetreService.getAccessibleSiteIds(userId, Role.COORDINATEUR)).thenReturn(Set.of());

        KpiSummaryResponse kpis = analyticsService.getKpis(userId, Role.COORDINATEUR, null);

        assertThat(kpis.ruchesTotales()).isZero();
        assertThat(kpis.recolteTotaleKg()).isEqualByComparingTo(BigDecimal.ZERO);
        verify(jdbcTemplate, never()).queryForObject(anyString(), any(RowMapper.class), any(Object[].class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getSiteComparison_forGlobalRole_queriesAllActiveSites() {
        UUID userId = UUID.randomUUID();
        when(perimetreService.hasGlobalAccess(Role.GESTIONNAIRE)).thenReturn(true);
        SiteComparisonResponse site = new SiteComparisonResponse(
                UUID.randomUUID(), "BF-BOBO", "Bobo-Dioulasso", "BF", 24, 2, new BigDecimal("420.5"), new BigDecimal("84.0")
        );
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of(site));

        List<SiteComparisonResponse> result = analyticsService.getSiteComparison(userId, Role.GESTIONNAIRE);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().codeSite()).isEqualTo("BF-BOBO");
    }
}
