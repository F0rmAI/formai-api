package com.formai.api.catalog.application.acl;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.services.MachineQueryService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
/**
 * CatalogContextFacadeImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class CatalogContextFacadeImplTest {
    @Mock MachineQueryService queries;
    @InjectMocks CatalogContextFacadeImpl facade;

    @Test
    void recognizesPublished() {
        when(queries.handle(new GetMachineByIdQuery(MACHINE_ID)))
                .thenReturn(Optional.of(published()));
        assertThat(facade.isMachinePublished(MACHINE_ID.value())).isTrue();
    }

    @Test
    void rejectsReview() {
        when(queries.handle(new GetMachineByIdQuery(MACHINE_ID)))
                .thenReturn(Optional.of(machine()));
        assertThat(facade.isMachinePublished(MACHINE_ID.value())).isFalse();
    }

    @Test
    void rejectsMissing() {
        when(queries.handle(new GetMachineByIdQuery(MACHINE_ID))).thenReturn(Optional.empty());
        assertThat(facade.isMachinePublished(MACHINE_ID.value())).isFalse();
    }

    @Test
    void exportsNeutralPublishedSnapshot() {
        when(queries.handle(new GetMachinesQuery(Optional.of(MachineStatus.PUBLISHED))))
                .thenReturn(List.of(published()));
        assertThat(facade.fetchPublishedMachines())
                .singleElement()
                .satisfies(
                        m -> {
                            assertThat(m.machineId()).isEqualTo(MACHINE_ID.value());
                            assertThat(m.name()).isEqualTo("Prensa de pierna 45°");
                        });
    }

    @Test
    void forwardsClientScopeAndPeriodToGuideViewQueries() {
        var views = mock(com.formai.api.catalog.domain.services.GuideViewQueryService.class);
        var facade = new CatalogContextFacadeImpl(queries, views);
        var client = UUID.randomUUID();
        var from = LocalDate.of(2026, 10, 1);
        var to = LocalDate.of(2026, 10, 31);
        var request =
                new com.formai.api.shared.contracts.catalog.GuideViewCountRequest(
                        List.of(MACHINE_ID.value()), List.of(client), from, to);
        var query =
                new com.formai.api.catalog.domain.model.queries.GetGuideViewCountsQuery(
                        List.of(MACHINE_ID),
                        List.of(
                                new com.formai.api.catalog.domain.model.valueobjects.ClientId(
                                        client)),
                        new com.formai.api.catalog.domain.model.valueobjects.ReportPeriod(
                                from, to));
        when(views.handle(query))
                .thenReturn(
                        List.of(
                                new com.formai.api.catalog.domain.model.readmodels.GuideViewCount(
                                        MACHINE_ID, 4)));
        assertThat(facade.fetchGuideViewCounts(request))
                .containsExactly(
                        new com.formai.api.shared.contracts.catalog.GuideViewCountSummary(
                                MACHINE_ID.value(), 4));
        verify(views).handle(query);
    }
}
