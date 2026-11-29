package com.formai.api.recognition.application.internal.commandservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.repositories.RecognizableMachineRepository;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognizableMachineCommandServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognizableMachineCommandServiceImplTest {
    @Mock RecognizableMachineRepository repository;
    @InjectMocks RecognizableMachineCommandServiceImpl service;

    @Test
    void createsPublishedProjection() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        assertThat(
                        service.handle(
                                        new SyncRecognizableMachineCommand(
                                                MACHINE_ID, "Prensa", "Piernas", true))
                                .orElseThrow()
                                .getAvailable())
                .isTrue();
    }

    @Test
    void retiresExistingProjectionKeepingName() {
        var machine = machine();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        service.handle(new SyncRecognizableMachineCommand(MACHINE_ID, "", "", false));
        assertThat(machine.getAvailable()).isFalse();
        assertThat(machine.getName()).isEqualTo("Prensa de pierna 45°");
    }

    @Test
    void instabilitySurvivesCatalogSync() {
        var machine = com.formai.api.recognition.RecognitionTestData.machine();
        when(repository.findById(machine.getId())).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        service.handle(
                new com.formai.api.recognition.domain.model.commands.MarkMachineUnstableCommand(
                        machine.getId()));
        service.handle(
                new com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand(
                        machine.getId(), "New name", "Piernas", true));
        Assertions.assertThat(machine.getStability().name()).isEqualTo("UNSTABLE");
    }

    @Test
    void cannotFlagUnknownMachine() {
        Assertions.assertThatThrownBy(
                        () ->
                                service.handle(
                                        new com.formai.api.recognition.domain.model.commands
                                                .MarkMachineUnstableCommand(
                                                com.formai.api.recognition.RecognitionTestData
                                                        .MACHINE_ID)))
                .isInstanceOf(
                        com.formai.api.recognition.domain.exceptions.MachineNotRecognizableException
                                .class);
    }
}
