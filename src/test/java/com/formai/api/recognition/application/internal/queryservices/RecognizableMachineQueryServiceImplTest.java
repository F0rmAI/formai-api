package com.formai.api.recognition.application.internal.queryservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.application.internal.outboundservices.acl.ExternalCatalogService;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.repositories.RecognizableMachineRepository;
import com.formai.api.recognition.domain.services.RecognizableMachineCommandService;
import com.formai.api.shared.contracts.catalog.PublishedMachine;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognizableMachineQueryServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognizableMachineQueryServiceImplTest {
    @Mock RecognizableMachineRepository repository;
    @Mock ExternalCatalogService catalog;
    @Mock RecognizableMachineCommandService commands;
    @InjectMocks RecognizableMachineQueryServiceImpl service;

    @Test
    void repairsMissingPublication() {
        when(catalog.fetchPublishedMachines())
                .thenReturn(
                        List.of(
                                new PublishedMachine(
                                        MACHINE_ID.value(), "Prensa de pierna 45°", "Cuádriceps")));
        when(commands.handle(any(com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand.class))).thenReturn(Optional.of(machine()));
        assertThat(service.handle(new GetRecognizableMachinesQuery(true))).hasSize(1);
        verify(commands)
                .handle(
                        new SyncRecognizableMachineCommand(
                                MACHINE_ID, "Prensa de pierna 45°", "Cuádriceps", true));
    }

    @Test
    void excludesStaleRetiredProjection() {
        when(catalog.fetchPublishedMachines()).thenReturn(List.of());
        assertThat(service.handle(new GetRecognizableMachinesQuery(true))).isEmpty();
        verifyNoInteractions(commands);
    }

    @Test
    void usesAlreadySyncedProjection() {
        var machine = machine();
        when(catalog.fetchPublishedMachines())
                .thenReturn(
                        List.of(
                                new PublishedMachine(
                                        MACHINE_ID.value(),
                                        machine.getName(),
                                        machine.getMuscleGroup())));
        when(repository.findAllByIds(List.of(MACHINE_ID))).thenReturn(List.of(machine));
        assertThat(service.handle(new GetRecognizableMachinesQuery(true))).containsExactly(machine);
        verifyNoInteractions(commands);
    }

    @Test
    void repairsMissedRetirement() {
        when(catalog.fetchPublishedMachines()).thenReturn(List.of());
        var stale = machine();
        when(repository.findAllAvailable()).thenReturn(List.of(stale));
        assertThat(service.handle(new GetRecognizableMachinesQuery(true))).isEmpty();
        verify(commands)
                .handle(
                        new SyncRecognizableMachineCommand(
                                MACHINE_ID, stale.getName(), stale.getMuscleGroup(), false));
    }
}
