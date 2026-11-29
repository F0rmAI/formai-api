package com.formai.api.notifications.application.internal.commandservices;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.UnregisterPushDeviceCommand;
import com.formai.api.notifications.domain.repositories.PushDeviceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.formai.api.notifications.NotificationsTestData.HOLDER_ID;
import static com.formai.api.notifications.NotificationsTestData.NOW;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PushDeviceCommandServiceImplTest {

    private static final String TOKEN = "ExponentPushToken[abc123XYZ]";

    @Mock
    PushDeviceRepository pushDeviceRepository;

    @InjectMocks
    PushDeviceCommandServiceImpl commandService;

    private static PushDevice device(String holderId) {
        return PushDevice.register(new RegisterPushDeviceCommand(holderId, TOKEN), NOW);
    }

    @Test
    void shouldRegisterANewDevice() {
        when(pushDeviceRepository.findByToken(TOKEN)).thenReturn(Optional.empty());
        when(pushDeviceRepository.save(any(PushDevice.class))).thenAnswer(call -> call.getArgument(0));

        var device = commandService.handle(new RegisterPushDeviceCommand(HOLDER_ID, TOKEN)).orElseThrow();

        assertThat(device.belongsTo(HOLDER_ID)).isTrue();
    }

    @Test
    void shouldKeepOneDeviceAndMoveItToTheSignedInClient() {
        var existing = device("previous-client");
        when(pushDeviceRepository.findByToken(TOKEN)).thenReturn(Optional.of(existing));
        when(pushDeviceRepository.save(existing)).thenReturn(existing);

        var device = commandService.handle(new RegisterPushDeviceCommand(HOLDER_ID, TOKEN)).orElseThrow();

        assertThat(device).isSameAs(existing);
        assertThat(device.belongsTo(HOLDER_ID)).isTrue();
    }

    @Test
    void shouldUnregisterOnlyTheOwnersDevice() {
        var own = device(HOLDER_ID);
        when(pushDeviceRepository.findByToken(TOKEN)).thenReturn(Optional.of(own));

        commandService.handle(new UnregisterPushDeviceCommand(HOLDER_ID, TOKEN));

        verify(pushDeviceRepository).delete(own);
    }

    @Test
    void shouldIgnoreAnotherClientsDevice() {
        var foreign = device("someone-else");
        when(pushDeviceRepository.findByToken(TOKEN)).thenReturn(Optional.of(foreign));

        commandService.handle(new UnregisterPushDeviceCommand(HOLDER_ID, TOKEN));

        verify(pushDeviceRepository, never()).delete(any());
    }
}
