package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.exceptions.RecognitionAttemptNotFoundException;
import com.formai.api.recognition.domain.services.RecognitionAttemptCommandService;
import com.formai.api.recognition.interfaces.rest.resources.RecognitionAttemptResource;
import com.formai.api.recognition.interfaces.rest.resources.SelectMachineResource;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * ManualSelectionsController for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@RestController
@RequestMapping("/api/v1/manual-selections")
@Tag(name = ApiTags.MACHINE_RECOGNITION, description = ApiTags.MACHINE_RECOGNITION_DESCRIPTION)
public class ManualSelectionsController {
    private final RecognitionAttemptCommandService commands;
    private final RecognitionAttemptAssembler assembler;

    public ManualSelectionsController(
            RecognitionAttemptCommandService commands, RecognitionAttemptAssembler assembler) {
        this.commands = commands;
        this.assembler = assembler;
    }

    @PostMapping
    public ResponseEntity<RecognitionAttemptResource> select(
            @Valid @RequestBody SelectMachineResource resource, Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        assembler.toResource(
                                commands.handle(
                                                assembler.toCommand(
                                                        UUID.fromString(authentication.getName()),
                                                        resource))
                                        .orElseThrow(RecognitionAttemptNotFoundException::new)));
    }
}
