package com.formai.api.recognition.application.internal.commandservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.domain.exceptions.InsufficientModelAccuracyException;
import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.events.ModelVersionActivated;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionModelCommandServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionModelCommandServiceImplTest {
    @Mock RecognitionModelRepository repository;
    @Mock ApplicationEventPublisher publisher;
    @InjectMocks RecognitionModelCommandServiceImpl service;

    @Test
    void savesCandidate() {
        var model = model();
        when(repository.findForUpdate(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        service.handle(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("90"), new BigDecimal("98")),
                        Instant.now()));
        verify(repository).save(model);
        verifyNoInteractions(publisher);
    }

    @Test
    void emitsActivationAfterSave() {
        var model = model();
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("85"), new BigDecimal("95")),
                        Instant.now()));
        when(repository.findForUpdate(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        when(repository.save(model)).thenReturn(model);
        service.handle(new ActivateModelVersionCommand(1));
        var order = inOrder(repository, publisher);
        order.verify(repository).save(model);
        order.verify(publisher).publishEvent(new ModelVersionActivated(1));
    }

    @Test
    void rejectsLowMetricsWithoutSaving() {
        var model = model();
        model.registerVersion(
                new RegisterModelVersionCommand(
                        1,
                        new AccuracyMetrics(new BigDecimal("80"), new BigDecimal("90")),
                        Instant.now()));
        when(repository.findForUpdate(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        assertThatThrownBy(() -> service.handle(new ActivateModelVersionCommand(1)))
                .isInstanceOf(InsufficientModelAccuracyException.class);
        verify(repository, never()).save(any());
        verifyNoInteractions(publisher);
    }

    @Test
    void persistsThreshold() {
        var model = model();
        when(repository.findForUpdate(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        when(repository.save(model)).thenReturn(model);
        assertThat(
                        service.handle(
                                        new UpdateConfidenceThresholdCommand(
                                                new ConfidenceThreshold(BigDecimal.ONE)))
                                .orElseThrow()
                                .getThreshold()
                                .value())
                .isEqualByComparingTo("1");
    }

    @Test
    void missingModelIsNotFound() {
        assertThatThrownBy(() -> service.handle(new ActivateModelVersionCommand(1)))
                .isInstanceOf(ModelVersionNotFoundException.class);
    }
}
