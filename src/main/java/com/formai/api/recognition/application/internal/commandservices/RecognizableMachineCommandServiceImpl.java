package com.formai.api.recognition.application.internal.commandservices;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.repositories.RecognizableMachineRepository;
import com.formai.api.recognition.domain.services.RecognizableMachineCommandService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * RecognizableMachineCommandServiceImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class RecognizableMachineCommandServiceImpl implements RecognizableMachineCommandService {
    private final RecognizableMachineRepository repository;

    public RecognizableMachineCommandServiceImpl(RecognizableMachineRepository repository) {
        this.repository = repository;
    }

    public Optional<RecognizableMachine> handle(
            com.formai.api.recognition.domain.model.commands.MarkMachineUnstableCommand command) {
        var machine =
                repository
                        .findById(command.machineId())
                        .filter(RecognizableMachine::getAvailable)
                        .orElseThrow(
                                com.formai.api.recognition.domain.exceptions
                                                .MachineNotRecognizableException
                                        ::new);
        machine.markUnstable();
        return Optional.of(repository.save(machine));
    }

    public Optional<RecognizableMachine> handle(SyncRecognizableMachineCommand command) {
        var machine =
                repository
                        .findById(command.machineId())
                        .orElse(RecognizableMachine.syncFrom(command));
        if (!command.available() && command.name().isBlank())
            command =
                    new SyncRecognizableMachineCommand(
                            command.machineId(),
                            machine.getName(),
                            machine.getMuscleGroup(),
                            false);
        machine.update(command);
        return Optional.of(repository.save(machine));
    }
}
