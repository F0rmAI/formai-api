package com.formai.api.recognition.domain.model.aggregates;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;

import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionResult;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionAttemptTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionAttemptTest {
    @Test
    void recognizesAtThreshold() {
        var attempt =
                RecognitionAttempt.fromPredictions(
                        command(false),
                        List.of(prediction(MACHINE_ID, "0.70")),
                        new ConfidenceThreshold(new BigDecimal("0.70")),
                        3);
        assertThat(attempt.getResult()).isEqualTo(RecognitionResult.RECOGNIZED);
        assertThat(attempt.getChosenMachineId()).isEqualTo(MACHINE_ID);
        assertThat(attempt.getModelVersion()).isEqualTo(3);
    }

    @Test
    void isUncertainBelowThreshold() {
        var attempt =
                RecognitionAttempt.fromPredictions(
                        command(false),
                        predictions(),
                        new ConfidenceThreshold(new BigDecimal("0.99")),
                        1);
        assertThat(attempt.isUncertain()).isTrue();
        assertThat(attempt.getChosenMachineId()).isNull();
    }

    @Test
    void sortsAndLimitsTopThree() {
        var p =
                List.of(
                        prediction(MACHINE_ID, "0.1"),
                        prediction(OTHER_MACHINE_ID, "0.2"),
                        prediction(new MachineId(UUID.randomUUID()), "0.3"),
                        prediction(new MachineId(UUID.randomUUID()), "0.4"));
        var attempt =
                RecognitionAttempt.fromPredictions(
                        command(false), p, new ConfidenceThreshold(BigDecimal.ONE), 1);
        assertThat(attempt.topThree())
                .extracting(x -> x.confidence().value())
                .containsExactly(
                        new BigDecimal("0.4"), new BigDecimal("0.3"), new BigDecimal("0.2"));
    }

    @Test
    void discardsUnauthorizedPhotoImmediately() {
        assertThat(attempt().getPhoto()).isNull();
    }

    @Test
    void keepsAuthorizedPhoto() {
        assertThat(
                        RecognitionAttempt.fromPredictions(
                                        command(true),
                                        predictions(),
                                        new ConfidenceThreshold(new BigDecimal("0.70")),
                                        1)
                                .getPhoto()
                                .mediaReference())
                .isEqualTo("photo.jpg");
    }

    @Test
    void failedAttemptHasNoLabelAndNoUnauthorizedPhoto() {
        var attempt = RecognitionAttempt.failed(command(false), 2);
        assertThat(attempt.getResult()).isEqualTo(RecognitionResult.FAILED);
        assertThat(attempt.getPredictions()).isEmpty();
        assertThat(attempt.getPhoto()).isNull();
    }

    @Test
    void emptyEligiblePredictionsRemainUncertain() {
        var attempt =
                RecognitionAttempt.fromPredictions(
                        command(false),
                        List.of(),
                        new ConfidenceThreshold(new BigDecimal("0.70")),
                        1);
        assertThat(attempt.isUncertain()).isTrue();
    }

    @Test
    void manualSelectionRecordsCorrectedLabel() {
        var attempt =
                RecognitionAttempt.fromManualSelection(
                        new SelectMachineManuallyCommand(CLIENT_ID, MACHINE_ID));
        assertThat(attempt.getResult()).isEqualTo(RecognitionResult.MANUALLY_SELECTED);
        assertThat(attempt.getFeedback().wasCorrect()).isFalse();
        assertThat(attempt.getFeedback().correctedMachineId()).contains(MACHINE_ID);
    }

    @Test
    void confirmationRecordsHit() {
        var attempt = attempt();
        attempt.confirm(new ConfirmRecognitionCommand(attempt.getId(), CLIENT_ID));
        assertThat(attempt.getFeedback().wasCorrect()).isTrue();
        assertThat(attempt.getPhoto()).isNull();
    }

    @Test
    void correctionPreservesPredictionsAndRecordsError() {
        var attempt = attempt();
        attempt.correct(
                new CorrectRecognitionCommand(attempt.getId(), CLIENT_ID, OTHER_MACHINE_ID));
        assertThat(attempt.getFeedback().wasCorrect()).isFalse();
        assertThat(attempt.getChosenMachineId()).isEqualTo(OTHER_MACHINE_ID);
        assertThat(attempt.getPredictions()).isEqualTo(predictions());
    }

    @Test
    void rejectsConfirmationOfUncertain() {
        var attempt =
                RecognitionAttempt.fromPredictions(
                        command(false), List.of(), new ConfidenceThreshold(BigDecimal.ONE), 1);
        assertThatThrownBy(
                        () ->
                                attempt.confirm(
                                        new ConfirmRecognitionCommand(attempt.getId(), CLIENT_ID)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsAnotherClient() {
        var attempt = attempt();
        assertThatThrownBy(
                        () ->
                                attempt.confirm(
                                        new ConfirmRecognitionCommand(
                                                attempt.getId(), new ClientId(UUID.randomUUID()))))
                .isInstanceOf(RecognitionAttemptNotFoundException.class);
    }

    @Test
    void correctedAttemptCannotLaterBeCountedAsModelHit() {
        var attempt = attempt();
        attempt.correct(
                new CorrectRecognitionCommand(attempt.getId(), CLIENT_ID, OTHER_MACHINE_ID));
        assertThatThrownBy(
                        () ->
                                attempt.confirm(
                                        new ConfirmRecognitionCommand(attempt.getId(), CLIENT_ID)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(attempt.getFeedback().wasCorrect()).isFalse();
    }
}
