package com.formai.api.notifications.application.internal.eventhandlers;

import com.formai.api.notifications.domain.model.commands.CancelWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleWorkoutRemindersCommand;
import com.formai.api.notifications.domain.services.NotificationCommandService;
import com.formai.api.tracking.domain.model.events.WorkoutSessionFinished;
import com.formai.api.tracking.domain.model.events.WorkoutSessionScheduled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkoutReminderEventHandlersTest {

    private static final UUID CLIENT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Mock
    NotificationCommandService notificationCommandService;

    @Mock
    PlatformTransactionManager transactionManager;

    private static WorkoutSessionScheduled scheduledFor(LocalDate day) {
        return new WorkoutSessionScheduled(UUID.randomUUID(), CLIENT_ID, day, "Día A", "America/Lima");
    }

    @Test
    void shouldRemindAtTheConfiguredHourOfTheClientsDay() {
        var handler = new WorkoutSessionScheduledEventHandler(notificationCommandService, transactionManager, 7);
        var future = LocalDate.now(ZoneId.of("America/Lima")).plusDays(2);

        handler.on(scheduledFor(future));

        var command = ArgumentCaptor.forClass(ScheduleWorkoutRemindersCommand.class);
        verify(notificationCommandService).handle(command.capture());
        assertThat(command.getValue().holderId()).isEqualTo(CLIENT_ID.toString());
        assertThat(command.getValue().dayLabel()).isEqualTo("Día A");
        assertThat(command.getValue().scheduledAt())
                .isEqualTo(future.atTime(7, 0).atZone(ZoneId.of("America/Lima")).toInstant());
    }

    @Test
    void shouldRemindAtOnceWhenTheHourHasAlreadyPassed() {
        var handler = new WorkoutSessionScheduledEventHandler(notificationCommandService, transactionManager, 7);
        var before = Instant.now();

        handler.on(scheduledFor(LocalDate.now(ZoneId.of("America/Lima")).minusDays(1)));

        var command = ArgumentCaptor.forClass(ScheduleWorkoutRemindersCommand.class);
        verify(notificationCommandService).handle(command.capture());
        assertThat(command.getValue().scheduledAt()).isAfterOrEqualTo(before);
    }

    @Test
    void shouldNotFailTheSchedulingWhenTheReminderCannotBeSaved() {
        var handler = new WorkoutSessionScheduledEventHandler(notificationCommandService, transactionManager, 7);
        when(notificationCommandService.handle(any(ScheduleWorkoutRemindersCommand.class)))
                .thenThrow(new IllegalStateException("database down"));

        assertThatCode(() -> handler.on(scheduledFor(LocalDate.now()))).doesNotThrowAnyException();
    }

    @Test
    void shouldCancelTheRemindersOfAFinishedSession() {
        var handler = new WorkoutSessionFinishedEventHandler(notificationCommandService, transactionManager);

        handler.on(new WorkoutSessionFinished(UUID.randomUUID(), CLIENT_ID, "COMPLETED"));

        verify(notificationCommandService).handle(new CancelWorkoutRemindersCommand(CLIENT_ID.toString()));
    }
}
