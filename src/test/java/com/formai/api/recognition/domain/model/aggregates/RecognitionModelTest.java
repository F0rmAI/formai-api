package com.formai.api.recognition.domain.model.aggregates;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;

import com.formai.api.recognition.domain.exceptions.InsufficientModelAccuracyException;
import com.formai.api.recognition.domain.exceptions.InvalidConfidenceThresholdException;
import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.ModelVersionStatus;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * RecognitionModelTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionModelTest {
    @Test
    void startsAtSeventyPercent() {
        assertThat(model().getThreshold().value()).isEqualByComparingTo("0.70");
        assertThat(model().activeVersion()).isEmpty();
    }

    @Test
    void registersCandidateAndActivatesAtGate() {
        var model = model();
        var version =
                model.registerVersion(
                        new RegisterModelVersionCommand(
                                1,
                                new AccuracyMetrics(new BigDecimal("85"), new BigDecimal("95")),
                                Instant.now()));
        assertThat(version.getStatus()).isEqualTo(ModelVersionStatus.CANDIDATE);
        model.activateVersion(new ActivateModelVersionCommand(1));
        assertThat(model.activeVersion()).contains(version);
    }

    @ParameterizedTest
    @CsvSource({"84.99,95", "85,94.99"})
    void rejectsInsufficientAccuracy(String top1, String top3) {
        var model = model();
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal(top1), new BigDecimal(top3)),
                        Instant.now()));
        assertThatThrownBy(() -> model.activateVersion(new ActivateModelVersionCommand(1)))
                .isInstanceOf(InsufficientModelAccuracyException.class);
        assertThat(model.activeVersion()).isEmpty();
    }

    @Test
    void retiresPreviousVersionOnActivation() {
        var model = model();
        var metrics = new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("98"));
        model.registerVersion(new RegisterModelVersionCommand(1, metrics, Instant.now()));
        model.registerVersion(new RegisterModelVersionCommand(2, metrics, Instant.now()));
        model.activateVersion(new ActivateModelVersionCommand(1));
        model.activateVersion(new ActivateModelVersionCommand(2));
        assertThat(model.getVersions().getFirst().getStatus())
                .isEqualTo(ModelVersionStatus.RETIRED);
        assertThat(model.activeVersion().orElseThrow().getNumber()).isEqualTo(2);
    }

    @Test
    void rejectsMissingVersion() {
        assertThatThrownBy(() -> model().activateVersion(new ActivateModelVersionCommand(99)))
                .isInstanceOf(ModelVersionNotFoundException.class);
    }

    @Test
    void rejectsDuplicateVersion() {
        var model = model();
        var command =
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("98")),
                        Instant.now());
        model.registerVersion(command);
        assertThatThrownBy(() -> model.registerVersion(command))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.1", "1.01"})
    void rejectsInvalidThreshold(String value) {
        assertThatThrownBy(() -> new ConfidenceThreshold(new BigDecimal(value)))
                .isInstanceOf(InvalidConfidenceThresholdException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "1"})
    void updatesThreshold(String value) {
        var model = model();
        model.updateThreshold(
                new UpdateConfidenceThresholdCommand(
                        new ConfidenceThreshold(new BigDecimal(value))));
        assertThat(model.getThreshold().value()).isEqualByComparingTo(value);
    }

    @Test
    void customGateCanActivateRealLowerMetricsAndPreservesDefaults() {
        var model = com.formai.api.recognition.RecognitionTestData.model();
        model.registerVersion(
                new com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand(
                        1,
                        new com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics(
                                new BigDecimal("70"), new BigDecimal("88")),
                        Instant.now()));
        var command =
                new com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand(1);
        Assertions.assertThatThrownBy(() -> model.activateVersion(command))
                .isInstanceOf(
                        com.formai.api.recognition.domain.exceptions
                                .InsufficientModelAccuracyException.class);
        model.activateVersion(command, new BigDecimal("70"), new BigDecimal("88"));
        Assertions.assertThat(model.activeVersion()).isPresent();
        Assertions.assertThatThrownBy(
                        () ->
                                model.activateVersion(
                                        command, new BigDecimal("71"), new BigDecimal("88")))
                .isInstanceOf(
                        com.formai.api.recognition.domain.exceptions
                                .InsufficientModelAccuracyException.class);
    }
}
