package com.formai.api.planning.application.internal.eventhandlers;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.events.MachineRetired;
import com.formai.api.planning.domain.model.commands.UnlinkRetiredMachineCommand;
import com.formai.api.planning.domain.model.valueobjects.MachineId;
import com.formai.api.planning.domain.services.ExerciseCommandService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

@ExtendWith(MockitoExtension.class)
/**
 * MachineRetiredEventHandlerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachineRetiredEventHandlerTest {
    @Mock ExerciseCommandService commands;
    @InjectMocks MachineRetiredEventHandler handler;

    @Test
    void delegatesUnlink() {
        var id = UUID.randomUUID();
        handler.on(new MachineRetired(id));
        verify(commands).handle(new UnlinkRetiredMachineCommand(new MachineId(id)));
    }
}
