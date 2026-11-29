package com.formai.api.notifications.application.internal.eventhandlers;

import com.formai.api.notifications.domain.model.commands.ScheduleWorkoutRemindersCommand;
import com.formai.api.notifications.domain.services.NotificationCommandService;
import com.formai.api.tracking.domain.model.events.WorkoutSessionScheduled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.ZoneId;

// Resilience: outbox. The handler only schedules the reminders (outbox rows) for the hour set in
// notifications.reminders.hour of the client's own day; PendingNotificationDispatcherJob delivers
// them. A session scheduled after that hour (an assignment made during the day) is reminded at once.
// If this handler fails after tracking's commit, that day has no reminder; the session itself and the
// in-app "today" view are unaffected, and the next scheduled session gets its reminder again.
@Component
public class WorkoutSessionScheduledEventHandler {

    private static final Logger log = LoggerFactory.getLogger(WorkoutSessionScheduledEventHandler.class);

    private final NotificationCommandService notificationCommandService;
    private final TransactionTemplate newTransaction;
    private final int reminderHour;

    public WorkoutSessionScheduledEventHandler(NotificationCommandService notificationCommandService,
                                               PlatformTransactionManager transactionManager,
                                               @Value("${notifications.reminders.hour:7}") int reminderHour) {
        this.notificationCommandService = notificationCommandService;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.reminderHour = reminderHour;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(WorkoutSessionScheduled event) {
        var reminderAt = event.scheduledFor().atTime(reminderHour, 0).atZone(ZoneId.of(event.timeZone())).toInstant();
        var now = Instant.now();
        var command = new ScheduleWorkoutRemindersCommand(event.clientId().toString(), event.dayLabel(),
                reminderAt.isBefore(now) ? now : reminderAt);
        try {
            newTransaction.executeWithoutResult(status -> notificationCommandService.handle(command));
        } catch (RuntimeException ex) {
            log.error("Could not schedule the workout reminder for client {}", event.clientId(), ex);
        }
    }
}
