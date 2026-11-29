package com.formai.api.recognition.infrastructure.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * PredictionEmbeddable for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Embeddable
public class PredictionEmbeddable {
    @Column(name = "machine_id")
    private UUID machineId;

    @Column(name = "confidence", precision = 10, scale = 9)
    private BigDecimal confidence;

    public PredictionEmbeddable() {}

    public UUID getMachineId() {
        return machineId;
    }

    public void setMachineId(UUID value) {
        this.machineId = value;
    }

    public BigDecimal getConfidence() {
        return confidence;
    }

    public void setConfidence(BigDecimal value) {
        this.confidence = value;
    }
}
