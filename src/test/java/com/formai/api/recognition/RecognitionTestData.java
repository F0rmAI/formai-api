package com.formai.api.recognition;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceScore;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.MachinePhoto;
import com.formai.api.recognition.domain.model.valueobjects.Prediction;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionTestData verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
public final class RecognitionTestData {
    public static final ClientId CLIENT_ID =
            new ClientId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
    public static final MachineId MACHINE_ID =
            new MachineId(UUID.fromString("22222222-2222-2222-2222-222222222222"));
    public static final MachineId OTHER_MACHINE_ID =
            new MachineId(UUID.fromString("44444444-4444-4444-4444-444444444444"));

    public static RecognizeMachineCommand command(boolean consent) {
        return new RecognizeMachineCommand(CLIENT_ID, new MachinePhoto("photo.jpg", consent));
    }

    public static List<Prediction> predictions() {
        return List.of(prediction(MACHINE_ID, "0.90"), prediction(OTHER_MACHINE_ID, "0.09"));
    }

    public static Prediction prediction(MachineId id, String score) {
        return new Prediction(id, new ConfidenceScore(new BigDecimal(score)));
    }

    public static RecognitionAttempt attempt() {
        return RecognitionAttempt.fromPredictions(
                command(false), predictions(), new ConfidenceThreshold(new BigDecimal("0.70")), 1);
    }

    public static RecognitionModel model() {
        return new RecognitionModel(RecognitionModel.DEFAULT_ID);
    }

    public static RecognizableMachine machine() {
        return RecognizableMachine.syncFrom(
                new SyncRecognizableMachineCommand(
                        MACHINE_ID, "Prensa de pierna 45°", "Cuádriceps", true));
    }
}
