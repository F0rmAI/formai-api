package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;
import com.formai.api.recognition.interfaces.rest.resources.RecognizableMachineResource;
import com.formai.api.recognition.interfaces.rest.transform.RecognizableMachineAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * RecognizableMachinesController for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@RestController
@RequestMapping("/api/v1/recognizable-machines")
@Tag(name = ApiTags.MACHINE_RECOGNITION, description = ApiTags.MACHINE_RECOGNITION_DESCRIPTION)
public class RecognizableMachinesController {
    private final RecognizableMachineQueryService queries;
    private final RecognizableMachineAssembler assembler;
    private final com.formai.api.recognition.domain.services.RecognizableMachineCommandService
            commands;

    public RecognizableMachinesController(
            RecognizableMachineQueryService queries,
            RecognizableMachineAssembler assembler,
            com.formai.api.recognition.domain.services.RecognizableMachineCommandService commands) {
        this.queries = queries;
        this.assembler = assembler;
        this.commands = commands;
    }

    @PostMapping("/{id}/instability-flags")
    public ResponseEntity<RecognizableMachineResource> flagUnstable(@PathVariable UUID id) {
        // Synchronize publications before marking, so a missed catalog event cannot hide a machine.
        queries.handle(new GetRecognizableMachinesQuery(true));
        var machine =
                commands.handle(
                                new com.formai.api.recognition.domain.model.commands
                                        .MarkMachineUnstableCommand(
                                        new com.formai.api.recognition.domain.model.valueobjects
                                                .MachineId(id)))
                        .orElseThrow(
                                com.formai.api.recognition.domain.exceptions
                                                .MachineNotRecognizableException
                                        ::new);
        return ResponseEntity.status(201).body(assembler.toResource(machine));
    }

    @GetMapping
    public List<RecognizableMachineResource> getAll() {
        return queries.handle(new GetRecognizableMachinesQuery(true)).stream()
                .map(assembler::toResource)
                .toList();
    }
}
