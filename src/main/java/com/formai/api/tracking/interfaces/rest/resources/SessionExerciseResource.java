package com.formai.api.tracking.interfaces.rest.resources;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record SessionExerciseResource(UUID exerciseId,
                                      String exerciseName,
                                      UUID machineId,
                                      int targetSets,
                                      int targetReps,
                                      @Schema(description = "Assigned load in kilograms; null means free load", nullable = true)
                                        BigDecimal targetLoadKg,
                                      List<SetEntryResource> sets) { }
