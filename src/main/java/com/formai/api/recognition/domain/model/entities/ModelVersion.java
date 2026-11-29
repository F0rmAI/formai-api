package com.formai.api.recognition.domain.model.entities;

import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ModelVersionStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * ModelVersion for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class ModelVersion {
    private int number;
    private ModelVersionStatus status;
    private AccuracyMetrics metrics;
    private Instant trainedAt;

    public ModelVersion() {}

    public ModelVersion(int number, AccuracyMetrics metrics, Instant trainedAt) {
        if (number < 1 || metrics == null || trainedAt == null)
            throw new IllegalArgumentException("Invalid model version");
        this.number = number;
        this.metrics = metrics;
        this.trainedAt = trainedAt;
        this.status = ModelVersionStatus.CANDIDATE;
    }

    public boolean meetsMinimumAccuracy() {
        return meetsMinimumAccuracy(BigDecimal.valueOf(85), BigDecimal.valueOf(95));
    }

    public boolean meetsMinimumAccuracy(BigDecimal minTopOne, BigDecimal minTopThree) {
        if (minTopOne == null
                || minTopThree == null
                || minTopOne.signum() < 0
                || minTopThree.signum() < 0
                || minTopOne.compareTo(BigDecimal.valueOf(100)) > 0
                || minTopThree.compareTo(BigDecimal.valueOf(100)) > 0)
            throw new IllegalArgumentException("Minimum accuracy must be between 0 and 100");
        return metrics.topOneAccuracy().compareTo(minTopOne) >= 0
                && metrics.topThreeAccuracy().compareTo(minTopThree) >= 0;
    }

    public void activate() {
        status = ModelVersionStatus.ACTIVE;
    }

    public void retire() {
        status = ModelVersionStatus.RETIRED;
    }

    public int getNumber() {
        return number;
    }

    public void setNumber(int value) {
        this.number = value;
    }

    public ModelVersionStatus getStatus() {
        return status;
    }

    public void setStatus(ModelVersionStatus value) {
        this.status = value;
    }

    public AccuracyMetrics getMetrics() {
        return metrics;
    }

    public void setMetrics(AccuracyMetrics value) {
        this.metrics = value;
    }

    public Instant getTrainedAt() {
        return trainedAt;
    }

    public void setTrainedAt(Instant value) {
        this.trainedAt = value;
    }
}
