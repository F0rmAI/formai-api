package com.formai.api.planning.application.internal.eventhandlers;

import com.formai.api.catalog.domain.model.events.MachineRetired;
import com.formai.api.planning.domain.model.commands.UnlinkRetiredMachineCommand;
import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.planning.domain.services.ExerciseCommandService;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Unlinks retired machines after catalog commits without deleting exercises or history.
 * Self-healing safety: if it fails, catalog stops serving the guide and rejects new links.
 *
 * @author Gonzalo Quedena
 */
@Component("planningMachineRetiredEventHandler")
public class MachineRetiredEventHandler {
    private final ExerciseCommandService commands;

    public MachineRetiredEventHandler(ExerciseCommandService commands) {
        this.commands = commands;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void on(MachineRetired event) {
        commands.handle(new UnlinkRetiredMachineCommand(new MachineId(event.machineId())));
    }
}
