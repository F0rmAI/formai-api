package com.formai.api.recognition.domain.model.valueobjects;

import java.util.Objects;

/**
 * Prediction for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record Prediction(MachineId machineId, ConfidenceScore confidence) {
    public Prediction {
        Objects.requireNonNull(machineId);
        Objects.requireNonNull(confidence);
    }
}
