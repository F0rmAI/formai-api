package com.formai.api.tracking.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

public record ExerciseToPerformResource(UUID exerciseId,
                                        String exerciseName,
                                      UUID machineId,
                                        int sets,
                                        int reps,
                                        @Schema(description = "Assigned load in kilograms; null means free load", nullable = true)
                                        BigDecimal targetLoadKg,
                                        int restSeconds) { }
