package com.formai.api.recognition.interfaces.rest.resources;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * RegisterModelVersionResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RegisterModelVersionResource(
        @Min(1) int number,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal topOneAccuracy,
        @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal topThreeAccuracy,
        @NotNull Instant trainedAt) {}
