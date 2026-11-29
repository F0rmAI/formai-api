package com.formai.api.planning.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

// Omitting an exercise from the list means free load. A listed exercise requires a nonnegative load.
public record AssignedLoadResource(@Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "1") int sessionOrder,
                                   @NotNull UUID exerciseId,
                                   @Schema(requiredMode = Schema.RequiredMode.REQUIRED, minimum = "0")
                                   BigDecimal targetLoadKg) { }
