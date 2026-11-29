package com.formai.api.planning.domain.model.valueobjects;

import com.formai.api.planning.domain.model.aggregates.Routine;

import java.time.LocalDate;
import java.util.List;

// The assignment a client follows: the routine at its current version, personalized with the
// assignment's loads, and the trainer's note (null when there is none).
public record ActiveAssignment(ClientId clientId, Routine routine, LocalDate startDate, TrainingDays trainingDays,
                               AssignmentNote note, List<AssignedLoad> loads) {

    public ActiveAssignment {
        loads = loads == null ? List.of() : List.copyOf(loads);
    }

    public ActiveAssignment(ClientId clientId, Routine routine, LocalDate startDate, TrainingDays trainingDays) {
        this(clientId, routine, startDate, trainingDays, null, List.of());
    }

}
