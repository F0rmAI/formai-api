package com.formai.api.recognition.infrastructure.persistence.transform;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * RecognitionJpaMappersTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionJpaMappersTest {
    @Test
    void retainsAuthorizedPhotoAndCorrection() {
        var mapper = Mappers.getMapper(RecognitionAttemptJpaMapper.class);
        var original =
                RecognitionAttempt.fromPredictions(
                        command(true),
                        predictions(),
                        new ConfidenceThreshold(new BigDecimal("0.70")),
                        1);
        original.correct(
                new CorrectRecognitionCommand(original.getId(), CLIENT_ID, OTHER_MACHINE_ID));
        var restored = mapper.toDomain(mapper.toEntity(original));
        assertThat(restored.getPhoto()).isEqualTo(original.getPhoto());
        assertThat(restored.getFeedback()).isEqualTo(original.getFeedback());
        assertThat(restored.getPredictions()).isEqualTo(original.getPredictions());
        assertThat(restored.getChosenMachineId()).isEqualTo(OTHER_MACHINE_ID);
    }

    @Test
    void unauthorizedPhotoCannotReappear() {
        var mapper = Mappers.getMapper(RecognitionAttemptJpaMapper.class);
        var restored = mapper.toDomain(mapper.toEntity(attempt()));
        assertThat(restored.getPhoto()).isNull();
        assertThat(restored.getFeedback()).isNull();
    }

    @Test
    void retainsModelVersionsMetricsAndThreshold() {
        var mapper = Mappers.getMapper(RecognitionModelJpaMapper.class);
        var model = model();
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("97")),
                        Instant.now()));
        model.activateVersion(new ActivateModelVersionCommand(1));
        var restored = mapper.toDomain(mapper.toEntity(model));
        assertThat(restored.activeVersion().orElseThrow().getMetrics())
                .isEqualTo(model.activeVersion().orElseThrow().getMetrics());
        assertThat(restored.getThreshold()).isEqualTo(model.getThreshold());
    }
}
