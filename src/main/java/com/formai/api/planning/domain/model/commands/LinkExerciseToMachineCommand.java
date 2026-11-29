package com.formai.api.planning.domain.model.commands;

import com.formai.api.planning.domain.model.valueobjects.ExerciseId;
import com.formai.api.planning.domain.model.valueobjects.MachineId;

// holderId is the trainer id, or null for the administrator-only global catalog scope.
public record LinkExerciseToMachineCommand(ExerciseId exerciseId, String holderId, MachineId machineId) { }
