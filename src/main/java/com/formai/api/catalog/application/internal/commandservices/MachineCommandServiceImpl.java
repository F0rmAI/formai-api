package com.formai.api.catalog.application.internal.commandservices;

import com.formai.api.catalog.domain.exceptions.MachineAlreadyExistsException;
import com.formai.api.catalog.domain.exceptions.MachineNotFoundException;
import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.RetireMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;
import com.formai.api.catalog.domain.model.events.MachinePublished;
import com.formai.api.catalog.domain.model.events.MachineRetired;
import com.formai.api.catalog.domain.model.events.UsageGuideUpdated;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.repositories.MachineRepository;
import com.formai.api.catalog.domain.services.MachineCommandService;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * MachineCommandServiceImpl for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional
public class MachineCommandServiceImpl implements MachineCommandService {
    private final MachineRepository repository;
    private final ApplicationEventPublisher publisher;
    private final com.formai.api.catalog.application.internal.outboundservices.drafts
                    .GuideDraftGenerationService
            drafts;

    public MachineCommandServiceImpl(
            MachineRepository repository,
            ApplicationEventPublisher publisher,
            com.formai.api.catalog.application.internal.outboundservices.drafts
                            .GuideDraftGenerationService
                    drafts) {
        this.repository = repository;
        this.publisher = publisher;
        this.drafts = drafts;
    }

    public Optional<Machine> handle(RegisterMachineCommand command) {
        if (repository.existsByName(command.name())) throw new MachineAlreadyExistsException();
        return Optional.of(repository.save(Machine.register(command)));
    }

    public Optional<Machine> handle(UpdateUsageGuideCommand command) {
        var machine = find(command.machineId());
        machine.updateGuide(command);
        var saved = repository.save(machine);
        publisher.publishEvent(new UsageGuideUpdated(machine.getId().value()));
        return Optional.of(saved);
    }

    public Optional<Machine> handle(PublishMachineCommand command) {
        var machine = find(command.machineId());
        machine.publish(command);
        var saved = repository.save(machine);
        publisher.publishEvent(
                new MachinePublished(
                        machine.getId().value(),
                        machine.getName().value(),
                        machine.getMuscleGroup().value()));
        return Optional.of(saved);
    }

    public Optional<Machine> handle(RetireMachineCommand command) {
        var machine = find(command.machineId());
        machine.retire();
        var saved = repository.save(machine);
        publisher.publishEvent(new MachineRetired(machine.getId().value()));
        return Optional.of(saved);
    }

    public Optional<Machine> handle(
            com.formai.api.catalog.domain.model.commands.GenerateGuideDraftCommand command) {
        var machine = find(command.machineId());
        if (machine.getStatus()
                != com.formai.api.catalog.domain.model.valueobjects.MachineStatus.IN_REVIEW)
            throw new com.formai.api.catalog.domain.exceptions.InvalidMachineStateException();
        machine.attachGuideDraft(
                drafts.draft(machine.getName().value(), machine.getMuscleGroup().value()));
        return Optional.of(repository.save(machine));
    }

    public void handle(
            com.formai.api.catalog.domain.model.commands.DiscardGuideDraftCommand command) {
        var machine = find(command.machineId());
        machine.discardDraft();
        repository.save(machine);
    }

    private Machine find(MachineId id) {
        return repository.findById(id).orElseThrow(MachineNotFoundException::new);
    }
}
