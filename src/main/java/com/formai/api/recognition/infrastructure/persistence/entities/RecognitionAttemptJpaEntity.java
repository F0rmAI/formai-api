package com.formai.api.recognition.infrastructure.persistence.entities;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionAttemptJpaEntity for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Entity
@Table(name = "recognition_attempts", schema = "recognition")
public class RecognitionAttemptJpaEntity {
    @Id private UUID id;

    @Column(name = "client_id", nullable = false)
    private UUID clientId;

    @Column(name = "photo_reference")
    private String photoReference;

    @Column(name = "photo_reuse_authorized", nullable = false)
    private boolean photoReuseAuthorized;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "attempt_predictions",
            schema = "recognition",
            joinColumns = @JoinColumn(name = "attempt_id"))
    @OrderColumn(name = "position")
    private List<PredictionEmbeddable> predictions = new ArrayList<>();

    @Column(name = "result", nullable = false, length = 24)
    private String result;

    @Column(name = "chosen_machine_id")
    private UUID chosenMachineId;

    @Column(name = "model_version", nullable = false)
    private int modelVersion;

    @Column(name = "feedback_correct")
    private Boolean feedbackCorrect;

    @Column(name = "corrected_machine_id")
    private UUID correctedMachineId;

    @Column(name = "feedback_at")
    private Instant feedbackAt;

    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;

    public RecognitionAttemptJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID value) {
        this.id = value;
    }

    public UUID getClientId() {
        return clientId;
    }

    public void setClientId(UUID value) {
        this.clientId = value;
    }

    public String getPhotoReference() {
        return photoReference;
    }

    public void setPhotoReference(String value) {
        this.photoReference = value;
    }

    public boolean getPhotoReuseAuthorized() {
        return photoReuseAuthorized;
    }

    public void setPhotoReuseAuthorized(boolean value) {
        this.photoReuseAuthorized = value;
    }

    public List<PredictionEmbeddable> getPredictions() {
        return predictions;
    }

    public void setPredictions(List<PredictionEmbeddable> value) {
        this.predictions = value;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String value) {
        this.result = value;
    }

    public UUID getChosenMachineId() {
        return chosenMachineId;
    }

    public void setChosenMachineId(UUID value) {
        this.chosenMachineId = value;
    }

    public int getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(int value) {
        this.modelVersion = value;
    }

    public Boolean getFeedbackCorrect() {
        return feedbackCorrect;
    }

    public void setFeedbackCorrect(Boolean value) {
        this.feedbackCorrect = value;
    }

    public UUID getCorrectedMachineId() {
        return correctedMachineId;
    }

    public void setCorrectedMachineId(UUID value) {
        this.correctedMachineId = value;
    }

    public Instant getFeedbackAt() {
        return feedbackAt;
    }

    public void setFeedbackAt(Instant value) {
        this.feedbackAt = value;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }

    public void setAttemptedAt(Instant value) {
        this.attemptedAt = value;
    }
}
