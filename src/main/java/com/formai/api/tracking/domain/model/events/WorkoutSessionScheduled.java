package com.formai.api.tracking.domain.model.events;

import java.time.LocalDate;
import java.util.UUID;

// timeZone is the client's IANA zone, so other contexts can turn the scheduled day into instants.
public record WorkoutSessionScheduled(UUID workoutSessionId, UUID clientId, LocalDate scheduledFor, String dayLabel,
                                      String timeZone) { }
