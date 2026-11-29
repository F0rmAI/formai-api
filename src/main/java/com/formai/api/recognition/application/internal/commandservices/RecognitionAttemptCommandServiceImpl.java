package com.formai.api.recognition.application.internal.commandservices;

import com.formai.api.recognition.application.internal.outboundservices.acl.ExternalCatalogService;
import com.formai.api.recognition.application.internal.outboundservices.inference.MachineRecognitionService;
import com.formai.api.recognition.application.internal.outboundservices.photos.PhotoStorageService;
import com.formai.api.recognition.domain.exceptions.MachineNotRecognizableException;
import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.exceptions.RecognitionServiceUnavailableException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.model.events.MachineRecognized;
import com.formai.api.recognition.domain.model.events.RecognitionCorrected;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.MachinePhoto;
import com.formai.api.recognition.domain.model.valueobjects.Prediction;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.domain.repositories.RecognitionAttemptRepository;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;
import com.formai.api.recognition.domain.services.RecognitionAttemptCommandService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * RecognitionAttemptCommandServiceImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional
public class RecognitionAttemptCommandServiceImpl implements RecognitionAttemptCommandService {
    private final RecognitionAttemptRepository repository;
    private final RecognitionModelRepository models;
    private final MachineRecognitionService inference;
    private final PhotoStorageService photos;
    private final ExternalCatalogService catalog;
    private final RecognizableMachineQueryService machines;
    private final ApplicationEventPublisher publisher;

    public RecognitionAttemptCommandServiceImpl(
            RecognitionAttemptRepository repository,
            RecognitionModelRepository models,
            MachineRecognitionService inference,
            PhotoStorageService photos,
            ExternalCatalogService catalog,
            RecognizableMachineQueryService machines,
            ApplicationEventPublisher publisher) {
        this.repository = repository;
        this.models = models;
        this.inference = inference;
        this.photos = photos;
        this.catalog = catalog;
        this.machines = machines;
        this.publisher = publisher;
    }

    public Optional<RecognitionAttempt> handle(RecognizeMachineCommand command) {
        var reference = command.photo().mediaReference();
        try {
            return recognize(
                    command,
                    photos.read(reference),
                    command.photo().reuseAuthorized() ? reference : null);
        } finally {
            if (!command.photo().reuseAuthorized()) photos.delete(reference);
        }
    }

    public Optional<RecognitionAttempt> handle(RecognizeMachineCommand command, byte[] photo) {
        return recognize(command, photo, null);
    }

    private Optional<RecognitionAttempt> recognize(
            RecognizeMachineCommand command, byte[] photo, String retainedReference) {
        var model =
                models.findById(RecognitionModel.DEFAULT_ID)
                        .orElseThrow(RecognitionServiceUnavailableException::new);
        List<Prediction> predictions;
        int version;
        // Synchronize version + predictions against an activation during this request.
        synchronized (inference) {
            predictions = inference.classify(photo);
            version = inference.activeModelVersion();
        }
        var available =
                machines.handle(new GetRecognizableMachinesQuery(true)).stream()
                        .map(RecognizableMachine::getId)
                        .collect(java.util.stream.Collectors.toSet());
        predictions =
                predictions.stream()
                        .filter(
                                p ->
                                        available.contains(p.machineId())
                                                && catalog.isMachinePublished(p.machineId()))
                        .toList();
        boolean readable = inference.isReadable(photo);
        String stored = null;
        if (command.photo().reuseAuthorized() && readable)
            stored = retainedReference == null ? photos.store(photo) : retainedReference;
        var effective =
                new RecognizeMachineCommand(
                        command.clientId(),
                        new MachinePhoto(stored, command.photo().reuseAuthorized()));
        // Empty inference denotes an unreadable image; valid images with no eligible label remain
        // uncertain.
        var attempt =
                readable
                        ? RecognitionAttempt.fromPredictions(
                                effective, predictions, model.getThreshold(), version)
                        : RecognitionAttempt.failed(effective, version);
        try {
            var saved = repository.save(attempt);
            emit(saved);
            return Optional.of(saved);
        } catch (RuntimeException ex) {
            if (stored != null && retainedReference == null) photos.delete(stored);
            throw ex;
        }
    }

    public Optional<RecognitionAttempt> handle(SelectMachineManuallyCommand command) {
        requirePublished(command.machineId());
        var attempt = repository.save(RecognitionAttempt.fromManualSelection(command));
        emit(attempt);
        return Optional.of(attempt);
    }

    public Optional<RecognitionAttempt> handle(ConfirmRecognitionCommand command) {
        var attempt = find(command.attemptId(), command.clientId());
        if (attempt.getChosenMachineId() != null) requirePublished(attempt.getChosenMachineId());
        attempt.confirm(command);
        return Optional.of(repository.save(attempt));
    }

    public Optional<RecognitionAttempt> handle(CorrectRecognitionCommand command) {
        var attempt = find(command.attemptId(), command.clientId());
        requirePublished(command.correctMachineId());
        attempt.correct(command);
        var saved = repository.save(attempt);
        publisher.publishEvent(
                new RecognitionCorrected(
                        attempt.getId().value(), command.correctMachineId().value()));
        return Optional.of(saved);
    }

    private RecognitionAttempt find(RecognitionAttemptId id, ClientId clientId) {
        return repository
                .findByIdAndClientId(id, clientId)
                .orElseThrow(RecognitionAttemptNotFoundException::new);
    }

    private void requirePublished(MachineId id) {
        if (!catalog.isMachinePublished(id)) throw new MachineNotRecognizableException();
        machines.handle(new GetRecognizableMachinesQuery(true));
    }

    private void emit(RecognitionAttempt attempt) {
        if (attempt.getChosenMachineId() != null)
            publisher.publishEvent(
                    new MachineRecognized(
                            attempt.getId().value(),
                            attempt.getClientId().value(),
                            attempt.getChosenMachineId().value(),
                            attempt.getResult().name()));
    }
}
