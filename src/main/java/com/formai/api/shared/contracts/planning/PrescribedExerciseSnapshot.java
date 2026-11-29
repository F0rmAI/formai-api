package com.formai.api.shared.contracts.planning;

import java.math.BigDecimal;
import java.util.UUID;

// A client prescription: targetLoadKg is the assignment load, or null for free load.
public record PrescribedExerciseSnapshot(UUID exerciseId,
                                         String exerciseName,
                                         int sets,
                                         int reps,
                                         BigDecimal targetLoadKg,
                                         int restSeconds) { }
