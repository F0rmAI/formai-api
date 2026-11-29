package com.formai.api.catalog.infrastructure.persistence.repositories;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand;
import com.formai.api.catalog.domain.model.valueobjects.*;
import com.formai.api.catalog.infrastructure.persistence.transform.GuideViewJpaMapper;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.*;
import java.util.*;

class GuideViewRepositoryImplTest {
    GuideViewJpaRepository jpa = mock(GuideViewJpaRepository.class);
    GuideViewRepositoryImpl repository =
            new GuideViewRepositoryImpl(jpa, Mappers.getMapper(GuideViewJpaMapper.class));
    ClientId client = new ClientId(UUID.randomUUID());
    ReportPeriod period = new ReportPeriod(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31));

    @Test
    void roundTripsViewWithRealMapper() {
        when(jpa.save(any())).thenAnswer(i -> i.getArgument(0));
        var original = GuideView.record(new RecordGuideViewCommand(MACHINE_ID, client));
        var saved = repository.save(original);
        assertThat(saved).usingRecursiveComparison().isEqualTo(original);
    }

    @Test
    void countsAllMachinesButOnlyRequestedClientsAndInclusiveDates() {
        var count = mock(GuideViewJpaRepository.Count.class);
        when(count.getMachineId()).thenReturn(MACHINE_ID.value());
        when(count.getViews()).thenReturn(3L);
        when(jpa.countAllViews(
                        List.of(client.value()),
                        Instant.parse("2026-10-01T00:00:00Z"),
                        Instant.parse("2026-11-01T00:00:00Z")))
                .thenReturn(List.of(count));
        assertThat(repository.countByMachineIdsAndPeriod(List.of(), List.of(client), period))
                .singleElement()
                .satisfies(v -> assertThat(v.views()).isEqualTo(3));
    }

    @Test
    void emptyClientsNeverFallsBackToGlobalCounts() {
        assertThat(repository.countByMachineIdsAndPeriod(List.of(), List.of(), period)).isEmpty();
        verifyNoInteractions(jpa);
    }

    @Test
    void specificMachineFilterReachesJpa() {
        repository.countByMachineIdsAndPeriod(List.of(MACHINE_ID), List.of(client), period);
        verify(jpa)
                .countViews(
                        List.of(MACHINE_ID.value()),
                        List.of(client.value()),
                        period.start(),
                        period.endExclusive());
    }
}
