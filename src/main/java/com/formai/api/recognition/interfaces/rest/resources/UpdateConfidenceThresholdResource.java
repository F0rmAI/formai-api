package com.formai.api.recognition.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * UpdateConfidenceThresholdResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record UpdateConfidenceThresholdResource(@NotNull BigDecimal value) {}
