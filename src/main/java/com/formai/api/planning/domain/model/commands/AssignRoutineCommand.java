package com.formai.api.planning.domain.model.commands;

import com.formai.api.planning.domain.model.valueobjects.AssignmentNote;
import com.formai.api.planning.domain.model.valueobjects.AssignedLoad;
import com.formai.api.planning.domain.model.valueobjects.ClientId;
import com.formai.api.planning.domain.model.valueobjects.RoutineId;
import com.formai.api.planning.domain.model.valueobjects.TrainingDays;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record AssignRoutineCommand(RoutineId routineId, ClientId clientId, String holderId, LocalDate startDate,
                                   TrainingDays trainingDays, Optional<AssignmentNote> note, List<AssignedLoad> loads) {

    public AssignRoutineCommand {
        loads = loads == null ? List.of() : List.copyOf(loads);
    }

    public AssignRoutineCommand(RoutineId routineId, ClientId clientId, String holderId, LocalDate startDate,
                                TrainingDays trainingDays, Optional<AssignmentNote> note) {
        this(routineId, clientId, holderId, startDate, trainingDays, note, List.of());
    }

    public AssignRoutineCommand(RoutineId routineId, ClientId clientId, String holderId, LocalDate startDate,
                                TrainingDays trainingDays) {
        this(routineId, clientId, holderId, startDate, trainingDays, Optional.empty(), List.of());
    }
}
