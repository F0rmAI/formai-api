package com.formai.api.planning.domain.model.entities;

import com.formai.api.planning.domain.exceptions.InvalidAssignedLoadException;
import com.formai.api.planning.domain.model.valueobjects.AssignmentNote;
import com.formai.api.planning.domain.model.valueobjects.AssignmentPeriod;
import com.formai.api.planning.domain.model.valueobjects.AssignedLoad;
import com.formai.api.planning.domain.model.valueobjects.RoutineId;
import com.formai.api.planning.domain.model.valueobjects.TrainingDays;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

public class Assignment {

    private final RoutineId routineId;
    private final TrainingDays trainingDays;
    private AssignmentPeriod period;
    // Optional: null when the trainer left no note.
    private AssignmentNote note;
    private List<AssignedLoad> loads;

    public Assignment(RoutineId routineId, AssignmentPeriod period, TrainingDays trainingDays, AssignmentNote note,
                      List<AssignedLoad> loads) {
        this.routineId = routineId;
        this.period = period;
        this.trainingDays = trainingDays;
        this.note = note;
        this.loads = loads == null ? List.of() : List.copyOf(loads);
    }

    public void close(LocalDate endDate) {
        this.period = period.endingOn(endDate);
    }

    // Each load must point at an exercise of a session of the routine version the client
    // follows, once at most.
    public void personalize(AssignmentNote note, List<AssignedLoad> loads, RoutineVersion version) {
        validateLoads(loads, version);
        this.note = note;
        this.loads = List.copyOf(loads);
    }

    public static void validateLoads(List<AssignedLoad> loads, RoutineVersion version) {
        var seen = new HashSet<String>();
        for (var load : loads) {
            if (!seen.add(load.sessionOrder() + "/" + load.exerciseId().value())) {
                throw new InvalidAssignedLoadException("An exercise of a session has only one assigned load");
            }
            var prescribed = version.getSessions().stream()
                    .filter(session -> session.getOrder() == load.sessionOrder())
                    .flatMap(session -> session.getExercises().stream())
                    .anyMatch(exercise -> exercise.getExerciseId().equals(load.exerciseId()));
            if (!prescribed) {
                throw new InvalidAssignedLoadException("Session " + load.sessionOrder()
                        + " of the routine does not prescribe exercise " + load.exerciseId().value());
            }
        }
    }

    public boolean isCurrent() {
        return period.endDate() == null;
    }

    public RoutineId getRoutineId() {
        return routineId;
    }

    public AssignmentPeriod getPeriod() {
        return period;
    }

    public TrainingDays getTrainingDays() {
        return trainingDays;
    }

    public AssignmentNote getNote() {
        return note;
    }

    public List<AssignedLoad> getLoads() {
        return loads;
    }
}
