package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.entities.ModelVersion;

import java.util.Optional;

/**
 * RecognitionModelCommandService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionModelCommandService {
    Optional<ModelVersion> handle(RegisterModelVersionCommand command);

    Optional<RecognitionModel> handle(ActivateModelVersionCommand command);

    Optional<RecognitionModel> handle(UpdateConfidenceThresholdCommand command);
}
