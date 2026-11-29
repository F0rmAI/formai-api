package com.formai.api.notifications.application.internal.eventhandlers;

import com.formai.api.notifications.domain.model.commands.CancelWorkoutRemindersCommand;
import com.formai.api.notifications.domain.services.NotificationCommandService;
import com.formai.api.tracking.domain.model.events.WorkoutSessionFinished;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

// Resilience: none needed. Cancelling only prevents a pending reminder for a session the client has
// already closed; if it fails after tracking's commit, the client may get one unneeded reminder.
@Component
public class WorkoutSessionFinishedEventHandler {

    private static final Logger log = LoggerFactory.getLogger(WorkoutSessionFinishedEventHandler.class);

    private final NotificationCommandService notificationCommandService;
    private final TransactionTemplate newTransaction;

    public WorkoutSessionFinishedEventHandler(NotificationCommandService notificationCommandService,
                                              PlatformTransactionManager transactionManager) {
        this.notificationCommandService = notificationCommandService;
        this.newTransaction = new TransactionTemplate(transactionManager);
        this.newTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void on(WorkoutSessionFinished event) {
        try {
            newTransaction.executeWithoutResult(status ->
                    notificationCommandService.handle(new CancelWorkoutRemindersCommand(event.clientId().toString())));
        } catch (RuntimeException ex) {
            log.error("Could not cancel the workout reminders for client {}", event.clientId(), ex);
        }
    }
}
