package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * PredictionResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record PredictionResource(UUID machineId, String machineName, BigDecimal confidence) {}
