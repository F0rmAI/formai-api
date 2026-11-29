package com.formai.api.recognition.application.internal.commandservices;

import static com.formai.api.recognition.RecognitionTestData.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.formai.api.recognition.application.internal.outboundservices.acl.ExternalCatalogService;
import com.formai.api.recognition.application.internal.outboundservices.inference.MachineRecognitionService;
import com.formai.api.recognition.application.internal.outboundservices.photos.PhotoStorageService;
import com.formai.api.recognition.domain.exceptions.MachineNotRecognizableException;
import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.events.MachineRecognized;
import com.formai.api.recognition.domain.model.events.RecognitionCorrected;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionResult;
import com.formai.api.recognition.domain.repositories.RecognitionAttemptRepository;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@ExtendWith(MockitoExtension.class)
/**
 * RecognitionAttemptCommandServiceImplTest verifies the context contract.
 *
 * @author Gonzalo Quedena
 */
class RecognitionAttemptCommandServiceImplTest {
    @Mock RecognitionAttemptRepository repository;
    @Mock RecognitionModelRepository models;
    @Mock MachineRecognitionService inference;
    @Mock PhotoStorageService photos;
    @Mock ExternalCatalogService catalog;
    @Mock RecognizableMachineQueryService machines;
    @Mock ApplicationEventPublisher publisher;
    @InjectMocks RecognitionAttemptCommandServiceImpl service;

    private void prepareRecognition(boolean readable) {
        when(models.findById(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model()));
        when(inference.classify(any()))
                .thenReturn(readable ? List.of(prediction(MACHINE_ID, "0.9")) : List.of());
        when(inference.activeModelVersion()).thenReturn(1);
        when(inference.isReadable(any())).thenReturn(readable);
        when(machines.handle(any(GetRecognizableMachinesQuery.class)))
                .thenReturn(List.of(machine()));
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        if (readable) when(catalog.isMachinePublished(MACHINE_ID)).thenReturn(true);
    }

    @Test
    void unauthorizedPhotoNeverTouchesStorage() {
        prepareRecognition(true);
        var attempt = service.handle(command(false), new byte[] {1}).orElseThrow();
        assertThat(attempt.getPhoto()).isNull();
        assertThat(attempt.getResult()).isEqualTo(RecognitionResult.RECOGNIZED);
        verifyNoInteractions(photos);
        verify(publisher).publishEvent(any(MachineRecognized.class));
    }

    @Test
    void authorizedPhotoIsRetained() {
        prepareRecognition(true);
        when(photos.store(any())).thenReturn("saved.jpg");
        var attempt = service.handle(command(true), new byte[] {1}).orElseThrow();
        assertThat(attempt.getPhoto().mediaReference()).isEqualTo("saved.jpg");
        verify(photos).store(any());
    }

    @Test
    void corruptImageBecomesFailed() {
        prepareRecognition(false);
        var attempt = service.handle(command(false), new byte[] {1}).orElseThrow();
        assertThat(attempt.getResult()).isEqualTo(RecognitionResult.FAILED);
        verifyNoInteractions(photos, publisher);
    }

    @Test
    void unavailableModelIs503AndSavesNothing() {
        when(models.findById(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model()));
        when(inference.classify(any())).thenThrow(new RecognitionServiceUnavailableException());
        assertThatThrownBy(() -> service.handle(command(false), new byte[] {1}))
                .isInstanceOf(RecognitionServiceUnavailableException.class);
        verifyNoInteractions(repository, photos);
    }

    @Test
    void retiredPredictionIsDropped() {
        prepareRecognition(true);
        when(catalog.isMachinePublished(MACHINE_ID)).thenReturn(false);
        var attempt = service.handle(command(false), new byte[] {1}).orElseThrow();
        assertThat(attempt.isUncertain()).isTrue();
        assertThat(attempt.getPredictions()).isEmpty();
    }

    @Test
    void raisedThresholdAppliesImmediately() {
        prepareRecognition(true);
        var model = model();
        model.updateThreshold(
                new UpdateConfidenceThresholdCommand(
                        new ConfidenceThreshold(new BigDecimal("0.99"))));
        when(models.findById(RecognitionModel.DEFAULT_ID)).thenReturn(Optional.of(model));
        assertThat(service.handle(command(false), new byte[] {1}).orElseThrow().isUncertain())
                .isTrue();
    }

    @Test
    void cleansRetainedPhotoOnSaveFailure() {
        prepareRecognition(true);
        when(photos.store(any())).thenReturn("saved.jpg");
        when(repository.save(any())).thenThrow(new IllegalStateException("failure"));
        assertThatThrownBy(() -> service.handle(command(true), new byte[] {1}))
                .isInstanceOf(IllegalStateException.class);
        verify(photos).delete("saved.jpg");
    }

    @Test
    void manualSelectionRequiresPublishedMachine() {
        assertThatThrownBy(
                        () ->
                                service.handle(
                                        new SelectMachineManuallyCommand(CLIENT_ID, MACHINE_ID)))
                .isInstanceOf(MachineNotRecognizableException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void manualSelectionRecordsLabel() {
        when(catalog.isMachinePublished(MACHINE_ID)).thenReturn(true);
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        var attempt =
                service.handle(new SelectMachineManuallyCommand(CLIENT_ID, MACHINE_ID))
                        .orElseThrow();
        assertThat(attempt.getFeedback().wasCorrect()).isFalse();
        verify(machines).handle(new GetRecognizableMachinesQuery(true));
    }

    @Test
    void confirmationIsOwnerScoped() {
        var attempt = attempt();
        when(repository.findByIdAndClientId(attempt.getId(), CLIENT_ID))
                .thenReturn(Optional.of(attempt));
        when(catalog.isMachinePublished(MACHINE_ID)).thenReturn(true);
        when(repository.save(attempt)).thenReturn(attempt);
        service.handle(new ConfirmRecognitionCommand(attempt.getId(), CLIENT_ID));
        assertThat(attempt.getFeedback().wasCorrect()).isTrue();
    }

    @Test
    void correctionChecksAvailabilityAndEmitsEvent() {
        var attempt = attempt();
        when(repository.findByIdAndClientId(attempt.getId(), CLIENT_ID))
                .thenReturn(Optional.of(attempt));
        when(catalog.isMachinePublished(OTHER_MACHINE_ID)).thenReturn(true);
        when(repository.save(attempt)).thenReturn(attempt);
        service.handle(new CorrectRecognitionCommand(attempt.getId(), CLIENT_ID, OTHER_MACHINE_ID));
        verify(publisher)
                .publishEvent(
                        new RecognitionCorrected(
                                attempt.getId().value(), OTHER_MACHINE_ID.value()));
    }

    @Test
    void anotherClientGetsNotFound() {
        assertThatThrownBy(
                        () ->
                                service.handle(
                                        new ConfirmRecognitionCommand(
                                                attempt().getId(),
                                                new ClientId(UUID.randomUUID()))))
                .isInstanceOf(RecognitionAttemptNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void referenceBasedHandlerDeletesUnauthorizedSourcePhoto() {
        prepareRecognition(true);
        when(photos.read("photo.jpg")).thenReturn(new byte[] {1});
        var attempt = service.handle(command(false)).orElseThrow();
        assertThat(attempt.getPhoto()).isNull();
        verify(photos).delete("photo.jpg");
        verify(photos, never()).store(any());
    }

    @Test
    void referenceBasedHandlerReusesAuthorizedFileWithoutCopying() {
        prepareRecognition(true);
        when(photos.read("photo.jpg")).thenReturn(new byte[] {1});
        var attempt = service.handle(command(true)).orElseThrow();
        assertThat(attempt.getPhoto().mediaReference()).isEqualTo("photo.jpg");
        verify(photos, never()).store(any());
        verify(photos, never()).delete(any());
    }
}
