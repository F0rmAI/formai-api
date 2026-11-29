package com.formai.api.recognition.application.internal.commandservices;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.*;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

class RecognitionActivationPropertiesTest {
    @Test
    void configuredPercentagesReachTheDomainGate() {
        var repository = mock(RecognitionModelRepository.class);
        var model = new RecognitionModel(RecognitionModel.DEFAULT_ID);
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("70"), new BigDecimal("88")),
                        Instant.now()));
        when(repository.findForUpdate(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        when(repository.save(model)).thenReturn(model);
        new ApplicationContextRunner()
                .withBean(RecognitionModelRepository.class, () -> repository)
                .withBean(RecognitionModelCommandServiceImpl.class)
                .withPropertyValues(
                        "formai.recognition.min-top-one-accuracy=70",
                        "formai.recognition.min-top-three-accuracy=88")
                .run(
                        context -> {
                            context.getBean(RecognitionModelCommandServiceImpl.class)
                                    .handle(new ActivateModelVersionCommand(1));
                            assertThat(model.activeVersion()).isPresent();
                        });
    }
}
