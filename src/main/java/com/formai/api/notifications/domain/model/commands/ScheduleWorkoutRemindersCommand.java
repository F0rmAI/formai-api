package com.formai.api.notifications.domain.model.commands;

import java.time.Instant;

// One reminder per registered device of the client, delivered at scheduledAt.
public record ScheduleWorkoutRemindersCommand(String holderId, String dayLabel, Instant scheduledAt) { }
