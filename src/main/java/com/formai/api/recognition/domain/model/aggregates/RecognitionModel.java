package com.formai.api.recognition.domain.model.aggregates;

import com.formai.api.recognition.domain.exceptions.InsufficientModelAccuracyException;
import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.entities.ModelVersion;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.ModelVersionStatus;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * RecognitionModel for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognitionModel {
    private RecognitionModelId id;
    private ConfidenceThreshold threshold;
    private List<ModelVersion> versions;

    public RecognitionModel() {}

    public static final RecognitionModelId DEFAULT_ID =
            new RecognitionModelId(UUID.fromString("00000000-0000-0000-0000-000000000001"));

    public RecognitionModel(RecognitionModelId id) {
        this.id = id;
        threshold = new ConfidenceThreshold(new BigDecimal("0.70"));
        versions = new ArrayList<>();
    }

    public ModelVersion registerVersion(RegisterModelVersionCommand command) {
        if (versions.stream().anyMatch(v -> v.getNumber() == command.number()))
            throw new IllegalArgumentException("Model version already exists");
        var version = new ModelVersion(command.number(), command.metrics(), command.trainedAt());
        versions.add(version);
        return version;
    }

    public void activateVersion(ActivateModelVersionCommand command) {
        activateVersion(command, BigDecimal.valueOf(85), BigDecimal.valueOf(95));
    }

    public void activateVersion(
            ActivateModelVersionCommand command, BigDecimal minTopOne, BigDecimal minTopThree) {
        var candidate =
                versions.stream()
                        .filter(v -> v.getNumber() == command.number())
                        .findFirst()
                        .orElseThrow(ModelVersionNotFoundException::new);
        if (!candidate.meetsMinimumAccuracy(minTopOne, minTopThree))
            throw new InsufficientModelAccuracyException(minTopOne, minTopThree);
        activeVersion().ifPresent(ModelVersion::retire);
        candidate.activate();
    }

    public void updateThreshold(UpdateConfidenceThresholdCommand command) {
        threshold = Objects.requireNonNull(command.threshold());
    }

    public Optional<ModelVersion> activeVersion() {
        return versions.stream()
                .filter(v -> v.getStatus() == ModelVersionStatus.ACTIVE)
                .findFirst();
    }

    public RecognitionModelId getId() {
        return id;
    }

    public void setId(RecognitionModelId value) {
        this.id = value;
    }

    public ConfidenceThreshold getThreshold() {
        return threshold;
    }

    public void setThreshold(ConfidenceThreshold value) {
        this.threshold = value;
    }

    public List<ModelVersion> getVersions() {
        return versions;
    }

    public void setVersions(List<ModelVersion> value) {
        this.versions = value;
    }
}
