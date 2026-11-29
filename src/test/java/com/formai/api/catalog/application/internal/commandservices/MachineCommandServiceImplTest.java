package com.formai.api.catalog.application.internal.commandservices;

import static com.formai.api.catalog.CatalogTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.exceptions.IncompleteUsageGuideException;
import com.formai.api.catalog.domain.exceptions.MachineAlreadyExistsException;
import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RetireMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.events.MachinePublished;
import com.formai.api.catalog.domain.model.events.MachineRetired;
import com.formai.api.catalog.domain.model.events.UsageGuideUpdated;
import com.formai.api.catalog.domain.model.valueobjects.CommonMistake;
import com.formai.api.catalog.domain.model.valueobjects.KeyStep;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.repositories.MachineRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * MachineCommandServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineCommandServiceImplTest {
    @Mock MachineRepository repository;

    @Mock
    com.formai.api.catalog.application.internal.outboundservices.drafts.GuideDraftGenerationService
            drafts;

    @Mock ApplicationEventPublisher publisher;
    @InjectMocks MachineCommandServiceImpl service;

    @Test
    void savesRegistration() {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        var result = service.handle(registerCommand()).orElseThrow();
        assertThat(result.getStatus()).isEqualTo(MachineStatus.IN_REVIEW);
        verifyNoInteractions(publisher);
    }

    @Test
    void rejectsDuplicateName() {
        when(repository.existsByName(any())).thenReturn(true);
        assertThatThrownBy(() -> service.handle(registerCommand()))
                .isInstanceOf(MachineAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void publishesOnlyAfterSaving() {
        var machine = machine();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        service.handle(new PublishMachineCommand(MACHINE_ID, ADMIN_ID));
        var order = inOrder(repository, publisher);
        order.verify(repository).save(machine);
        order.verify(publisher)
                .publishEvent(
                        new MachinePublished(
                                MACHINE_ID.value(),
                                machine.getName().value(),
                                machine.getMuscleGroup().value()));
    }

    @Test
    void publishesRetirement() {
        var machine = published();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        service.handle(new RetireMachineCommand(MACHINE_ID));
        verify(publisher).publishEvent(new MachineRetired(MACHINE_ID.value()));
        assertThat(machine.isPublished()).isFalse();
    }

    @Test
    void emitsGuideUpdate() {
        var machine = machine();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        service.handle(
                new UpdateUsageGuideCommand(
                        MACHINE_ID,
                        Optional.empty(),
                        List.of(new KeyStep("Paso", false)),
                        List.of(new CommonMistake("Error"))));
        verify(publisher).publishEvent(new UsageGuideUpdated(MACHINE_ID.value()));
    }

    @Test
    void missingMachineIsNotFound() {
        assertThatThrownBy(() -> service.handle(new RetireMachineCommand(MACHINE_ID)))
                .isInstanceOf(MachineNotFoundException.class);
    }

    @Test
    void incompleteGuideDoesNotSaveOrPublish() {
        var machine = machine();
        machine.setReferencePhotos(List.of());
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        assertThatThrownBy(() -> service.handle(new PublishMachineCommand(MACHINE_ID, ADMIN_ID)))
                .isInstanceOf(IncompleteUsageGuideException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(publisher);
    }

    @Test
    void generatesAndDiscardsDraftWithoutPublishingIt() {
        var machine = machine();
        var draft =
                new com.formai.api.catalog.domain.model.entities.GuideDraft(
                        List.of("Paso"), List.of("Error"), Instant.now());
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(repository.save(machine)).thenReturn(machine);
        when(drafts.draft(machine.getName().value(), machine.getMuscleGroup().value()))
                .thenReturn(draft);
        var generated =
                service.handle(
                                new com.formai.api.catalog.domain.model.commands
                                        .GenerateGuideDraftCommand(MACHINE_ID))
                        .orElseThrow();
        assertThat(generated.getDraft()).isEqualTo(draft);
        assertThat(generated.isPublished()).isFalse();
        service.handle(
                new com.formai.api.catalog.domain.model.commands.DiscardGuideDraftCommand(
                        MACHINE_ID));
        assertThat(machine.getDraft()).isNull();
        verifyNoInteractions(publisher);
    }

    @Test
    void publishedMachineDoesNotCallLlm() {
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(published()));
        assertThatThrownBy(
                        () ->
                                service.handle(
                                        new com.formai.api.catalog.domain.model.commands
                                                .GenerateGuideDraftCommand(MACHINE_ID)))
                .isInstanceOf(
                        com.formai.api.catalog.domain.exceptions.InvalidMachineStateException
                                .class);
        verifyNoInteractions(drafts);
    }

    @Test
    void llmFailureDoesNotSaveDraft() {
        var machine = machine();
        when(repository.findById(MACHINE_ID)).thenReturn(Optional.of(machine));
        when(drafts.draft(anyString(), anyString()))
                .thenThrow(
                        new com.formai.api.catalog.domain.exceptions
                                .GuideDraftGenerationUnavailableException());
        assertThatThrownBy(
                        () ->
                                service.handle(
                                        new com.formai.api.catalog.domain.model.commands
                                                .GenerateGuideDraftCommand(MACHINE_ID)))
                .isInstanceOf(
                        com.formai.api.catalog.domain.exceptions
                                .GuideDraftGenerationUnavailableException.class);
        verify(repository, never()).save(any());
    }
}
