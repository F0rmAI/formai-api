package com.formai.api.notifications.application.internal.commandservices;

import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.UnregisterPushDeviceCommand;
import com.formai.api.notifications.domain.repositories.PushDeviceRepository;
import com.formai.api.notifications.domain.services.PushDeviceCommandService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class PushDeviceCommandServiceImpl implements PushDeviceCommandService {

    private final PushDeviceRepository pushDeviceRepository;

    public PushDeviceCommandServiceImpl(PushDeviceRepository pushDeviceRepository) {
        this.pushDeviceRepository = pushDeviceRepository;
    }

    // Registering is idempotent: the app registers on every sign-in. A token already known for
    // another account moves to the caller, because only the signed-in client should get reminders.
    @Override
    @Transactional
    public Optional<PushDevice> handle(RegisterPushDeviceCommand command) {
        var now = Instant.now();
        var device = pushDeviceRepository.findByToken(command.token())
                .map(existing -> {
                    if (!existing.belongsTo(command.holderId())) {
                        existing.moveTo(command.holderId(), now);
                    }
                    return existing;
                })
                .orElseGet(() -> PushDevice.register(command, now));
        return Optional.of(pushDeviceRepository.save(device));
    }

    // Only the owner can remove a device; an unknown token is already unregistered.
    @Override
    @Transactional
    public void handle(UnregisterPushDeviceCommand command) {
        pushDeviceRepository.findByToken(command.token())
                .filter(device -> device.belongsTo(command.holderId()))
                .ifPresent(pushDeviceRepository::delete);
    }
}
