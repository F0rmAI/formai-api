package com.formai.api.catalog.application.internal.queryservices;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.queries.GetGuideViewCountsQuery;
import com.formai.api.catalog.domain.model.valueobjects.*;
import com.formai.api.catalog.domain.repositories.GuideViewRepository;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.*;

class GuideViewQueryServiceImplTest {
    GuideViewRepository repository = mock(GuideViewRepository.class);
    GuideViewQueryServiceImpl service = new GuideViewQueryServiceImpl(repository);
    ReportPeriod period = new ReportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Test
    void noClientsIsAlwaysEmpty() {
        assertThat(service.handle(new GetGuideViewCountsQuery(List.of(), List.of(), period)))
                .isEmpty();
        verifyNoInteractions(repository);
    }

    @Test
    void allMachinesStillRequiresClientScope() {
        var clients = List.of(new ClientId(UUID.randomUUID()));
        service.handle(new GetGuideViewCountsQuery(List.of(), clients, period));
        verify(repository).countByMachineIdsAndPeriod(List.of(), clients, period);
    }
}
