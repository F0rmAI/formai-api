package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.exceptions.ModelVersionNotFoundException;
import com.formai.api.recognition.domain.model.aggregates.RecognitionModel;
import com.formai.api.recognition.domain.model.queries.GetRecognitionModelQuery;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionModelId;
import com.formai.api.recognition.domain.services.RecognitionModelCommandService;
import com.formai.api.recognition.domain.services.RecognitionModelQueryService;
import com.formai.api.recognition.interfaces.rest.resources.CreateModelActivationResource;
import com.formai.api.recognition.interfaces.rest.resources.ModelVersionResource;
import com.formai.api.recognition.interfaces.rest.resources.RecognitionModelResource;
import com.formai.api.recognition.interfaces.rest.resources.RegisterModelVersionResource;
import com.formai.api.recognition.interfaces.rest.resources.UpdateConfidenceThresholdResource;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionModelAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * RecognitionModelsController for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@RestController
@RequestMapping("/api/v1/recognition-models")
@Tag(name = ApiTags.RECOGNITION_MODELS, description = ApiTags.RECOGNITION_MODELS_DESCRIPTION)
public class RecognitionModelsController {
    private final RecognitionModelCommandService commands;
    private final RecognitionModelQueryService queries;
    private final RecognitionModelAssembler assembler;

    public RecognitionModelsController(
            RecognitionModelCommandService commands,
            RecognitionModelQueryService queries,
            RecognitionModelAssembler assembler) {
        this.commands = commands;
        this.queries = queries;
        this.assembler = assembler;
    }

    private void requireDefaultId(UUID id) {
        if (!RecognitionModel.DEFAULT_ID.value().equals(id))
            throw new ModelVersionNotFoundException();
    }

    @GetMapping("/{id}")
    public RecognitionModelResource getById(@PathVariable UUID id) {
        return assembler.toResource(
                queries.handle(new GetRecognitionModelQuery(new RecognitionModelId(id)))
                        .orElseThrow(ModelVersionNotFoundException::new));
    }

    @PutMapping("/{id}/confidence-threshold")
    public RecognitionModelResource updateThreshold(
            @PathVariable UUID id, @Valid @RequestBody UpdateConfidenceThresholdResource resource) {
        requireDefaultId(id);
        return assembler.toResource(
                commands.handle(assembler.toCommand(resource))
                        .orElseThrow(ModelVersionNotFoundException::new));
    }

    @PostMapping("/{id}/versions")
    public ResponseEntity<ModelVersionResource> registerVersion(
            @PathVariable UUID id, @Valid @RequestBody RegisterModelVersionResource resource) {
        requireDefaultId(id);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(assembler.toCommand(resource))
                                        .orElseThrow(ModelVersionNotFoundException::new)));
    }

    @PostMapping("/{id}/activations")
    public ResponseEntity<RecognitionModelResource> activate(
            @PathVariable UUID id, @Valid @RequestBody CreateModelActivationResource resource) {
        requireDefaultId(id);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(assembler.toCommand(resource))
                                        .orElseThrow(ModelVersionNotFoundException::new)));
    }
}
