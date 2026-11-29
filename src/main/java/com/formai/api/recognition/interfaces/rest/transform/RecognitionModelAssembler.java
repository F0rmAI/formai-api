package com.formai.api.recognition.interfaces.rest.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.commands.ActivateModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.RegisterModelVersionCommand;
import com.formai.api.recognition.domain.model.commands.UpdateConfidenceThresholdCommand;
import com.formai.api.recognition.domain.model.entities.ModelVersion;
import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;
import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;
import com.formai.api.recognition.interfaces.rest.resources.CreateModelActivationResource;
import com.formai.api.recognition.interfaces.rest.resources.ModelVersionResource;
import com.formai.api.recognition.interfaces.rest.resources.RecognitionModelResource;
import com.formai.api.recognition.interfaces.rest.resources.RegisterModelVersionResource;
import com.formai.api.recognition.interfaces.rest.resources.UpdateConfidenceThresholdResource;

import org.springframework.stereotype.Component;

/**
 * RecognitionModelAssembler for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Component
public class RecognitionModelAssembler {
    public RecognitionModelResource toResource(RecognitionModel model) {
        return new RecognitionModelResource(
                model.getId().value(),
                model.getThreshold().value(),
                model.activeVersion().map(ModelVersion::getNumber).orElse(null),
                model.getVersions().stream().map(this::toResource).toList());
    }

    public ModelVersionResource toResource(ModelVersion version) {
        return new ModelVersionResource(
                version.getNumber(),
                version.getStatus().name(),
                version.getMetrics().topOneAccuracy(),
                version.getMetrics().topThreeAccuracy(),
                version.getTrainedAt());
    }

    public RegisterModelVersionCommand toCommand(RegisterModelVersionResource resource) {
        return new RegisterModelVersionCommand(
                resource.number(),
                new AccuracyMetrics(resource.topOneAccuracy(), resource.topThreeAccuracy()),
                resource.trainedAt());
    }

    public ActivateModelVersionCommand toCommand(CreateModelActivationResource resource) {
        return new ActivateModelVersionCommand(resource.versionNumber());
    }

    public UpdateConfidenceThresholdCommand toCommand(UpdateConfidenceThresholdResource resource) {
        return new UpdateConfidenceThresholdCommand(new ConfidenceThreshold(resource.value()));
    }
}
