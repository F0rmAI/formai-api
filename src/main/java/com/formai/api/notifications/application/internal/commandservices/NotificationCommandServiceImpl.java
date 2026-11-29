package com.formai.api.notifications.application.internal.commandservices;

import com.formai.api.notifications.application.internal.outboundservices.email.EmailDeliveryService;
import com.formai.api.notifications.application.internal.outboundservices.push.PushDeliveryService;
import com.formai.api.notifications.domain.model.commands.CancelWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.valueobjects.Channel;
import com.formai.api.notifications.domain.model.valueobjects.NotificationType;
import com.formai.api.notifications.domain.repositories.PushDeviceRepository;
import java.util.List;
import com.formai.api.notifications.domain.model.aggregates.Notification;
import com.formai.api.notifications.domain.model.commands.ScheduleNotificationCommand;
import com.formai.api.notifications.domain.model.commands.SendNotificationCommand;
import com.formai.api.notifications.domain.model.valueobjects.NotificationStatus;
import com.formai.api.notifications.domain.repositories.NotificationRepository;
import com.formai.api.notifications.domain.services.NotificationCommandService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class NotificationCommandServiceImpl implements NotificationCommandService {

    private static final Logger log = LoggerFactory.getLogger(NotificationCommandServiceImpl.class);

    static final String REMINDER_TITLE = "Hoy toca entrenar";

    private final NotificationRepository notificationRepository;
    private final EmailDeliveryService emailDeliveryService;
    private final PushDeliveryService pushDeliveryService;
    private final PushDeviceRepository pushDeviceRepository;

    public NotificationCommandServiceImpl(NotificationRepository notificationRepository,
                                          EmailDeliveryService emailDeliveryService,
                                          PushDeliveryService pushDeliveryService,
                                          PushDeviceRepository pushDeviceRepository) {
        this.notificationRepository = notificationRepository;
        this.emailDeliveryService = emailDeliveryService;
        this.pushDeliveryService = pushDeliveryService;
        this.pushDeviceRepository = pushDeviceRepository;
    }

    // A newer notification of the same type for the same destination replaces the ones still
    // pending (scheduled, or failed and waiting for a retry): a new password reset link invalidates
    // the previous one, and a new reminder replaces the previous one on that phone.
    @Override
    @Transactional
    public Optional<Notification> handle(ScheduleNotificationCommand command) {
        Stream.of(NotificationStatus.SCHEDULED, NotificationStatus.FAILED)
                .flatMap(status -> notificationRepository.findAllByHolderIdAndStatus(command.holderId(), status).stream())
                .filter(pending -> pending.getType() == command.type() && pending.isPending()
                        && pending.getDestination().equals(command.destination()))
                .forEach(pending -> {
                    pending.cancel();
                    notificationRepository.save(pending);
                });
        return Optional.of(notificationRepository.save(Notification.schedule(command)));
    }

    // FR-019: one push per registered phone. A client without devices gets no reminder.
    @Override
    @Transactional
    public List<Notification> handle(ScheduleWorkoutRemindersCommand command) {
        var body = "Tu sesión " + command.dayLabel() + " te espera en FormAI.";
        return pushDeviceRepository.findAllByHolderId(command.holderId()).stream()
                .map(device -> handle(new ScheduleNotificationCommand(command.holderId(), Channel.PUSH,
                        NotificationType.WORKOUT_REMINDER, device.getToken(), REMINDER_TITLE, body,
                        command.scheduledAt())).orElseThrow())
                .toList();
    }

    // A session that is already closed needs no reminder (FR-019: no reminder for a completed session).
    @Override
    @Transactional
    public void handle(CancelWorkoutRemindersCommand command) {
        Stream.of(NotificationStatus.SCHEDULED, NotificationStatus.FAILED)
                .flatMap(status -> notificationRepository.findAllByHolderIdAndStatus(command.holderId(), status).stream())
                .filter(pending -> pending.getType() == NotificationType.WORKOUT_REMINDER && pending.isPending())
                .forEach(pending -> {
                    pending.cancel();
                    notificationRepository.save(pending);
                });
    }

    @Override
    @Transactional
    public void handle(SendNotificationCommand command) {
        var now = Instant.now();
        var notification = notificationRepository.findById(command.notificationId())
                .filter(found -> found.isDue(now));
        if (notification.isEmpty()) {
            return;
        }
        var pending = notification.get();
        boolean delivered;
        try {
            delivered = pending.getChannel() == Channel.PUSH
                    ? pushDeliveryService.send(pending.getDestination(), pending.getSubject(), pending.getBody())
                    : emailDeliveryService.send(pending.getDestination(), pending.getSubject(), pending.getBody());
        } catch (RuntimeException ex) {
            log.warn("Could not deliver notification {}", pending.getId().value(), ex);
            delivered = false;
        }
        if (delivered) {
            pending.markSent(now);
        } else {
            pending.markFailed();
        }
        notificationRepository.save(pending);
    }
}
