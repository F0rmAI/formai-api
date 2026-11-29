package com.formai.api.recognition.infrastructure.persistence.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * ModelVersionEmbeddable for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Embeddable
public class ModelVersionEmbeddable {
    @Column(name = "version_number")
    private int number;

    @Column(name = "status", length = 20)
    private String status;

    @Column(name = "top_one_accuracy", precision = 6, scale = 3)
    private BigDecimal topOneAccuracy;

    @Column(name = "top_three_accuracy", precision = 6, scale = 3)
    private BigDecimal topThreeAccuracy;

    @Column(name = "trained_at")
    private Instant trainedAt;

    public ModelVersionEmbeddable() {}

    public int getNumber() {
        return number;
    }

    public void setNumber(int value) {
        this.number = value;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String value) {
        this.status = value;
    }

    public BigDecimal getTopOneAccuracy() {
        return topOneAccuracy;
    }

    public void setTopOneAccuracy(BigDecimal value) {
        this.topOneAccuracy = value;
    }

    public BigDecimal getTopThreeAccuracy() {
        return topThreeAccuracy;
    }

    public void setTopThreeAccuracy(BigDecimal value) {
        this.topThreeAccuracy = value;
    }

    public Instant getTrainedAt() {
        return trainedAt;
    }

    public void setTrainedAt(Instant value) {
        this.trainedAt = value;
    }
}
