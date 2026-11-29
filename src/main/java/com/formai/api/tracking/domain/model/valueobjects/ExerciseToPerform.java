package com.formai.api.tracking.domain.model.valueobjects;

import java.math.BigDecimal;

// targetLoadKg is null for free load; rest always comes from the routine template.
public record ExerciseToPerform(ExerciseId exerciseId,
                                String exerciseName,
                                int sets,
                                int reps,
                                BigDecimal targetLoadKg,
                                int restSeconds) { }
