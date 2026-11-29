package com.formai.api.recognition.application.internal.eventhandlers;

import com.formai.api.catalog.domain.model.events.MachinePublished;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.services.RecognizableMachineCommandService;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Updates the local recognition projection after catalog commits. Self-healing: subsequent
 * predictions/manual selections reconcile with the published catalog; retired machines are also
 * filtered through the catalog facade on every prediction.
 *
 * @author Gonzalo Quedena
 */
@Component("recognitionMachinePublishedEventHandler")
public class MachinePublishedEventHandler {
    private final RecognizableMachineCommandService commands;

    public MachinePublishedEventHandler(RecognizableMachineCommandService commands) {
        this.commands = commands;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(MachinePublished event) {
        commands.handle(
                new SyncRecognizableMachineCommand(
                        new MachineId(event.machineId()), event.name(), event.muscleGroup(), true));
    }
}
