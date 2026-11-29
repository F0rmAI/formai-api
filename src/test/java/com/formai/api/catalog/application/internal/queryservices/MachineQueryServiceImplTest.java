package com.formai.api.catalog.application.internal.queryservices;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.queries.GetPublishedUsageGuideQuery;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.repositories.MachineRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * MachineQueryServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineQueryServiceImplTest {
    @Mock MachineRepository repository;
    @InjectMocks MachineQueryServiceImpl service;

    @Test
    void findsById() {
        var machine = machine();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        assertThat(service.handle(new GetMachineByIdQuery(MACHINE_ID))).containsSame(machine);
    }

    @Test
    void missingIdIsEmpty() {
        assertThat(service.handle(new GetMachineByIdQuery(MACHINE_ID))).isEmpty();
    }

    @Test
    void listsByStatus() {
        when(repository.findAllByStatus(Optional.of(MachineStatus.IN_REVIEW)))
                .thenReturn(List.of(machine()));
        assertThat(service.handle(new GetMachinesQuery(Optional.of(MachineStatus.IN_REVIEW))))
                .hasSize(1);
    }

    @Test
    void unpublishedGuideIsHidden() {
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine()));
        assertThat(service.handle(new GetPublishedUsageGuideQuery(MACHINE_ID))).isEmpty();
    }

    @Test
    void retiredGuideIsHidden() {
        var machine = published();
        machine.retire();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        assertThat(service.handle(new GetPublishedUsageGuideQuery(MACHINE_ID))).isEmpty();
    }

    @Test
    void publishedGuideIsVisible() {
        var machine = published();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        assertThat(service.handle(new GetPublishedUsageGuideQuery(MACHINE_ID)))
                .containsSame(machine.getUsageGuide());
    }
}
