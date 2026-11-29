package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.queries.GetRecognitionAttemptByIdQuery;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.domain.services.RecognitionAttemptCommandService;
import com.formai.api.recognition.domain.services.RecognitionAttemptQueryService;
import com.formai.api.recognition.interfaces.rest.resources.CreateRecognitionAttemptResource;
import com.formai.api.recognition.interfaces.rest.resources.CreateRecognitionCorrectionResource;
import com.formai.api.recognition.interfaces.rest.resources.RecognitionAttemptResource;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.UUID;

/**
 * RecognitionAttemptsController for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@RestController
@RequestMapping("/api/v1/recognition-attempts")
@Tag(name = ApiTags.MACHINE_RECOGNITION, description = ApiTags.MACHINE_RECOGNITION_DESCRIPTION)
public class RecognitionAttemptsController {
    private final RecognitionAttemptCommandService commands;
    private final RecognitionAttemptQueryService queries;
    private final RecognitionAttemptAssembler assembler;

    public RecognitionAttemptsController(
            RecognitionAttemptCommandService commands,
            RecognitionAttemptQueryService queries,
            RecognitionAttemptAssembler assembler) {
        this.commands = commands;
        this.queries = queries;
        this.assembler = assembler;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<RecognitionAttemptResource> recognize(
            @RequestParam(defaultValue = "false") boolean reuseAuthorized,
            @RequestPart("photo") MultipartFile photo,
            Authentication authentication)
            throws IOException {
        if (!"image/jpeg".equals(photo.getContentType()) || photo.getSize() > 10 * 1024 * 1024)
            throw new IllegalArgumentException("Only JPEG photos up to 10 MB are allowed");
        var command =
                assembler.toCommand(
                        UUID.fromString(authentication.getName()),
                        new CreateRecognitionAttemptResource(reuseAuthorized));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(command, photo.getBytes())
                                        .orElseThrow(RecognitionAttemptNotFoundException::new)));
    }

    @GetMapping("/{id}")
    public RecognitionAttemptResource getById(
            @PathVariable UUID id, Authentication authentication) {
        return assembler.toResource(
                queries.handle(
                                new GetRecognitionAttemptByIdQuery(
                                        new RecognitionAttemptId(id),
                                        new ClientId(UUID.fromString(authentication.getName()))))
                        .orElseThrow(RecognitionAttemptNotFoundException::new));
    }

    @PostMapping("/{id}/confirmations")
    public ResponseEntity<RecognitionAttemptResource> confirm(
            @PathVariable UUID id, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(
                                                new ConfirmRecognitionCommand(
                                                        new RecognitionAttemptId(id),
                                                        new ClientId(
                                                                UUID.fromString(
                                                                        authentication.getName()))))
                                        .orElseThrow(RecognitionAttemptNotFoundException::new)));
    }

    @PostMapping("/{id}/corrections")
    public ResponseEntity<RecognitionAttemptResource> correct(
            @PathVariable UUID id,
            @Valid @RequestBody CreateRecognitionCorrectionResource resource,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(
                                                assembler.toCommand(
                                                        id,
                                                        UUID.fromString(authentication.getName()),
                                                        resource))
                                        .orElseThrow(RecognitionAttemptNotFoundException::new)));
    }
}
