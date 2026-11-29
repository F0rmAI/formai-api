package com.formai.api.notifications.domain.services;

import com.formai.api.notifications.domain.model.aggregates.Notification;
import com.formai.api.notifications.domain.model.commands.CancelWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleNotificationCommand;
import com.formai.api.notifications.domain.model.commands.ScheduleWorkoutRemindersCommand;
import com.formai.api.notifications.domain.model.commands.SendNotificationCommand;

import java.util.List;
import java.util.Optional;

public interface NotificationCommandService {

    Optional<Notification> handle(ScheduleNotificationCommand command);

    List<Notification> handle(ScheduleWorkoutRemindersCommand command);

    void handle(CancelWorkoutRemindersCommand command);

    void handle(SendNotificationCommand command);
}
