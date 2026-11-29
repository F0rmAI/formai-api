package com.formai.api.recognition.application.internal.eventhandlers;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.catalog.domain.model.events.MachinePublished;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.services.RecognizableMachineCommandService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
/**
 * MachinePublishedEventHandlerTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class MachinePublishedEventHandlerTest {
    @Mock RecognizableMachineCommandService commands;
    @InjectMocks MachinePublishedEventHandler handler;

    @Test
    void delegatesToCommandService() {
        handler.on(new MachinePublished(MACHINE_ID.value(), "Prensa", "Piernas"));
        verify(commands)
                .handle(new SyncRecognizableMachineCommand(MACHINE_ID, "Prensa", "Piernas", true));
    }
}
