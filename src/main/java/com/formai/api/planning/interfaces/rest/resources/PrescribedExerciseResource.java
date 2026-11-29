package com.formai.api.planning.interfaces.rest.resources;

import java.util.UUID;

public record PrescribedExerciseResource(UUID exerciseId,
                                         String exerciseName,
                                         int sets,
                                         int reps,

                                         int restSeconds) { }
