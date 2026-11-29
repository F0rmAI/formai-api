package com.formai.api.recognition.domain.model.aggregates;

import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.model.entities.RecognitionFeedback;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.MachinePhoto;
import com.formai.api.recognition.domain.model.valueobjects.Prediction;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionResult;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * RecognitionAttempt for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognitionAttempt {
    private RecognitionAttemptId id;
    private ClientId clientId;
    private MachinePhoto photo;
    private List<Prediction> predictions;
    private RecognitionResult result;
    private MachineId chosenMachineId;
    private int modelVersion;
    private RecognitionFeedback feedback;
    private Instant attemptedAt;

    public RecognitionAttempt() {}

    private static RecognitionAttempt create(ClientId client, int version) {
        var attempt = new RecognitionAttempt();
        attempt.id = new RecognitionAttemptId(UUID.randomUUID());
        attempt.clientId = client;
        attempt.modelVersion = version;
        attempt.attemptedAt = Instant.now();
        attempt.predictions = List.of();
        return attempt;
    }

    public static RecognitionAttempt fromPredictions(
            RecognizeMachineCommand command,
            List<Prediction> predictions,
            ConfidenceThreshold threshold,
            int modelVersion) {
        var attempt = create(command.clientId(), modelVersion);
        attempt.photo = command.photo();
        attempt.predictions =
                predictions.stream()
                        .sorted(
                                Comparator.comparing((Prediction p) -> p.confidence().value())
                                        .reversed())
                        .limit(3)
                        .toList();
        attempt.result =
                !attempt.predictions.isEmpty()
                                && attempt.predictions
                                                .getFirst()
                                                .confidence()
                                                .value()
                                                .compareTo(threshold.value())
                                        >= 0
                        ? RecognitionResult.RECOGNIZED
                        : RecognitionResult.UNCERTAIN;
        if (attempt.result == RecognitionResult.RECOGNIZED)
            attempt.chosenMachineId = attempt.predictions.getFirst().machineId();
        attempt.discardPhotoUnlessAuthorized();
        return attempt;
    }

    public static RecognitionAttempt failed(RecognizeMachineCommand command, int modelVersion) {
        var attempt = create(command.clientId(), modelVersion);
        attempt.photo = command.photo();
        attempt.result = RecognitionResult.FAILED;
        attempt.discardPhotoUnlessAuthorized();
        return attempt;
    }

    public static RecognitionAttempt fromManualSelection(SelectMachineManuallyCommand command) {
        var attempt = create(command.clientId(), 0);
        attempt.chosenMachineId = command.machineId();
        attempt.result = RecognitionResult.MANUALLY_SELECTED;
        attempt.feedback =
                new RecognitionFeedback(false, Optional.of(command.machineId()), Instant.now());
        return attempt;
    }

    public void confirm(ConfirmRecognitionCommand command) {
        requireOwner(command.attemptId(), command.clientId());
        if (result != RecognitionResult.RECOGNIZED
                || chosenMachineId == null
                || (feedback != null && !feedback.wasCorrect()))
            throw new IllegalArgumentException("Only a recognized machine can be confirmed");
        feedback = new RecognitionFeedback(true, Optional.empty(), Instant.now());
        discardPhotoUnlessAuthorized();
    }

    public void correct(CorrectRecognitionCommand command) {
        requireOwner(command.attemptId(), command.clientId());
        chosenMachineId = command.correctMachineId();
        feedback =
                new RecognitionFeedback(
                        false, Optional.of(command.correctMachineId()), Instant.now());
        discardPhotoUnlessAuthorized();
    }

    private void requireOwner(RecognitionAttemptId id, ClientId client) {
        if (!this.id.equals(id) || !this.clientId.equals(client))
            throw new com.formai.api.recognition.domain.exceptions
                    .RecognitionAttemptNotFoundException();
    }

    public List<Prediction> topThree() {
        return predictions.stream().limit(3).toList();
    }

    public boolean isUncertain() {
        return result == RecognitionResult.UNCERTAIN;
    }

    public void discardPhotoUnlessAuthorized() {
        if (photo != null && !photo.reuseAuthorized()) photo = null;
    }

    public RecognitionAttemptId getId() {
        return id;
    }

    public void setId(RecognitionAttemptId value) {
        this.id = value;
    }

    public ClientId getClientId() {
        return clientId;
    }

    public void setClientId(ClientId value) {
        this.clientId = value;
    }

    public MachinePhoto getPhoto() {
        return photo;
    }

    public void setPhoto(MachinePhoto value) {
        this.photo = value;
    }

    public List<Prediction> getPredictions() {
        return predictions;
    }

    public void setPredictions(List<Prediction> value) {
        this.predictions = value;
    }

    public RecognitionResult getResult() {
        return result;
    }

    public void setResult(RecognitionResult value) {
        this.result = value;
    }

    public MachineId getChosenMachineId() {
        return chosenMachineId;
    }

    public void setChosenMachineId(MachineId value) {
        this.chosenMachineId = value;
    }

    public int getModelVersion() {
        return modelVersion;
    }

    public void setModelVersion(int value) {
        this.modelVersion = value;
    }

    public RecognitionFeedback getFeedback() {
        return feedback;
    }

    public void setFeedback(RecognitionFeedback value) {
        this.feedback = value;
    }

    public Instant getAttemptedAt() {
        return attemptedAt;
    }

    public void setAttemptedAt(Instant value) {
        this.attemptedAt = value;
    }
}
