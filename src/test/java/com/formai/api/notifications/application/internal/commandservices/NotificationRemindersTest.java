package com.formai.api.notifications.application.internal.commandservices;

import com.formai.api.notifications.application.internal.outboundservices.email.EmailDeliveryService;
import com.formai.api.notifications.application.internal.outboundservices.push.PushDeliveryService;
import com.formai.api.notifications.domain.model.aggregates.Notification;
import com.formai.api.notifications.domain.model.aggregates.PushDevice;
import com.formai.api.notifications.domain.model.commands.CancelWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.RegisterPushDeviceCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleNotificationCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.SendNotificationCommand;
import com.formai.api.notifications.domain.model.valueobjects.Channel;
import com.formai.api.notifications.domain.model.valueobjects.NotificationStatus;
import com.formai.api.notifications.domain.model.valueobjects.NotificationType;
import com.formai.api.notifications.domain.repositories.NotificationRepository;
import com.formai.api.notifications.domain.repositories.PushDeviceRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.formai.api.notifications.NotificationsTestData.HOLDER_ID;
import static com.formai.api.notifications.NotificationsTestData.NOW;
import static com.formai.api.notifications.NotificationsTestData.scheduledPasswordResetEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationRemindersTest {

    private static final String PHONE = "ExponentPushToken[abc123XYZ]";
    private static final String TABLET = "ExpoPushToken[tablet-1]";

    @Mock
    NotificationRepository notificationRepository;

    @Mock
    EmailDeliveryService emailDeliveryService;

    @Mock
    PushDeliveryService pushDeliveryService;

    @Mock
    PushDeviceRepository pushDeviceRepository;

    @InjectMocks
    NotificationCommandServiceImpl commandService;

    private static PushDevice device(String token) {
        return PushDevice.register(new RegisterPushDeviceCommand(HOLDER_ID, token), NOW);
    }

    private static Notification reminder(String token) {
        return Notification.schedule(new ScheduleNotificationCommand(HOLDER_ID, Channel.PUSH,
                NotificationType.WORKOUT_REMINDER, token, "Hoy toca entrenar", "Tu sesión Día A te espera.", NOW));
    }

    @Test
    void shouldScheduleOneReminderPerRegisteredDevice() {
        when(pushDeviceRepository.findAllByHolderId(HOLDER_ID)).thenReturn(List.of(device(PHONE), device(TABLET)));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));

        var reminders = commandService.handle(new ScheduleWorkoutRemindersCommand(HOLDER_ID, "Día A", NOW));

        assertThat(reminders).extracting(Notification::getDestination).containsExactly(PHONE, TABLET);
        assertThat(reminders).allSatisfy(notification -> {
            assertThat(notification.getChannel()).isEqualTo(Channel.PUSH);
            assertThat(notification.getType()).isEqualTo(NotificationType.WORKOUT_REMINDER);
            assertThat(notification.getBody()).contains("Día A");
            assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
        });
    }

    @Test
    void shouldScheduleNothingForAClientWithoutDevices() {
        when(pushDeviceRepository.findAllByHolderId(HOLDER_ID)).thenReturn(List.of());

        assertThat(commandService.handle(new ScheduleWorkoutRemindersCommand(HOLDER_ID, "Día A", NOW))).isEmpty();
        verify(notificationRepository, never()).save(any());
    }

    @Test
    void shouldReplaceOnlyThePendingReminderOfTheSamePhone() {
        var samePhone = reminder(PHONE);
        var otherPhone = reminder(TABLET);
        when(pushDeviceRepository.findAllByHolderId(HOLDER_ID)).thenReturn(List.of(device(PHONE)));
        when(notificationRepository.findAllByHolderIdAndStatus(HOLDER_ID, NotificationStatus.SCHEDULED))
                .thenReturn(List.of(samePhone, otherPhone));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(call -> call.getArgument(0));

        commandService.handle(new ScheduleWorkoutRemindersCommand(HOLDER_ID, "Día B", NOW));

        assertThat(samePhone.getStatus()).isEqualTo(NotificationStatus.CANCELLED);
        assertThat(otherPhone.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
    }

    @Test
    void shouldCancelPendingRemindersButNotOtherNotifications() {
        var pendingReminder = reminder(PHONE);
        var resetEmail = scheduledPasswordResetEmail();
        when(notificationRepository.findAllByHolderIdAndStatus(HOLDER_ID, NotificationStatus.SCHEDULED))
                .thenReturn(List.of(pendingReminder, resetEmail));
        when(notificationRepository.findAllByHolderIdAndStatus(HOLDER_ID, NotificationStatus.FAILED))
                .thenReturn(List.of());

        commandService.handle(new CancelWorkoutRemindersCommand(HOLDER_ID));

        assertThat(pendingReminder.getStatus()).isEqualTo(NotificationStatus.CANCELLED);
        assertThat(resetEmail.getStatus()).isEqualTo(NotificationStatus.SCHEDULED);
        verify(notificationRepository).save(pendingReminder);
    }

    @Test
    void shouldDeliverAPushNotificationThroughThePushService() {
        var due = reminder(PHONE);
        when(notificationRepository.findById(due.getId())).thenReturn(Optional.of(due));
        when(pushDeliveryService.send(PHONE, "Hoy toca entrenar", "Tu sesión Día A te espera.")).thenReturn(true);

        commandService.handle(new SendNotificationCommand(due.getId()));

        assertThat(due.getStatus()).isEqualTo(NotificationStatus.SENT);
        verifyNoInteractions(emailDeliveryService);
        verify(notificationRepository).save(due);
    }
}
