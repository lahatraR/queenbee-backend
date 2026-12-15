package com.queenbee.api.analytics;

import com.queenbee.api.analytics.dto.KpiSummaryResponse;
import com.queenbee.api.analytics.service.AnalyticsService;
import com.queenbee.api.common.PerimetreService;
import com.queenbee.api.common.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Query results are checked against a real database in AnalyticsApiIntegrationTest;
 * this test covers the case where no query must run at all.
 */
@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private NamedParameterJdbcTemplate jdbc;
    @Mock
    private PerimetreService perimetreService;

    @InjectMocks
    private AnalyticsService analyticsService;

    @Test
    void coordinatorWithoutSites_getsEmptyResultsWithoutQuery() {
        UUID userId = UUID.randomUUID();
        when(perimetreService.hasGlobalAccess(Role.COORDINATEUR)).thenReturn(false);
        when(perimetreService.getAccessibleSiteIds(userId, Role.COORDINATEUR)).thenReturn(Set.of());

        KpiSummaryResponse kpis = analyticsService.getKpis(userId, Role.COORDINATEUR, null);

        assertThat(kpis.ruchesTotales()).isZero();
        assertThat(kpis.recolteTotaleKg()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(analyticsService.getSiteComparison(userId, Role.COORDINATEUR)).isEmpty();
        assertThat(analyticsService.getMapPoints(userId, Role.COORDINATEUR)).isEmpty();
        verifyNoInteractions(jdbc);
    }
}
