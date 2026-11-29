package com.formai.api.notifications.domain.services;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.UnregisterPushDeviceCommand;

import java.util.Optional;

public interface PushDeviceCommandService {

    Optional<PushDevice> handle(RegisterPushDeviceCommand command);

    void handle(UnregisterPushDeviceCommand command);
}
