package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;

import java.util.Optional;

/**
 * RecognizableMachineCommandService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognizableMachineCommandService {
    Optional<RecognizableMachine> handle(
            com.formai.api.recognition.domain.model.commands.MarkMachineUnstableCommand command);

    Optional<RecognizableMachine> handle(SyncRecognizableMachineCommand command);
}
