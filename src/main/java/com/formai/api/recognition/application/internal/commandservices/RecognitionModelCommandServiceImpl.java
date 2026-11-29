package com.formai.api.recognition.application.internal.commandservices;

import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.entities.ModelVersion;
import com.formai.api.recognition.domain.model.events.ModelVersionActivated;
import com.formai.api.recognition.domain.repositories.RecognitionModelRepository;
import com.formai.api.recognition.domain.services.RecognitionModelCommandService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * RecognitionModelCommandServiceImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional
public class RecognitionModelCommandServiceImpl implements RecognitionModelCommandService {
    private final RecognitionModelRepository repository;
    private final ApplicationEventPublisher publisher;

    @Value("${formai.recognition.min-top-one-accuracy:85}")
    private BigDecimal minTopOne = BigDecimal.valueOf(85);

    @Value("${formai.recognition.min-top-three-accuracy:95}")
    private BigDecimal minTopThree = BigDecimal.valueOf(95);

    public RecognitionModelCommandServiceImpl(
            RecognitionModelRepository repository, ApplicationEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Optional<ModelVersion> handle(RegisterModelVersionCommand command) {
        var model = find();
        var version = model.registerVersion(command);
        repository.save(model);
        return Optional.of(version);
    }

    public Optional<RecognitionModel> handle(ActivateModelVersionCommand command) {
        var model = find();
        model.activateVersion(command, minTopOne, minTopThree);
        var saved = repository.save(model);
        publisher.publishEvent(new ModelVersionActivated(command.number()));
        return Optional.of(saved);
    }

    public Optional<RecognitionModel> handle(UpdateConfidenceThresholdCommand command) {
        var model = find();
        model.updateThreshold(command);
        return Optional.of(repository.save(model));
    }

    private RecognitionModel find() {
        return repository
                .findForUpdate(RecognitionModel.DEFAULT_ID)
                .orElseThrow(ModelVersionNotFoundException::new);
    }
}
