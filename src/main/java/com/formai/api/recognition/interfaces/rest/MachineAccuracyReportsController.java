package com.formai.api.recognition.interfaces.rest;

import com.formai.api.recognition.domain.model.queries.*;
import com.formai.api.recognition.domain.model.valueobjects.ReportPeriod;
import com.formai.api.recognition.domain.services.RecognitionAttemptQueryService;
import com.formai.api.recognition.interfaces.rest.resources.*;
import com.formai.api.recognition.interfaces.rest.transform.RecognitionAttemptAssembler;
import com.formai.api.shared.interfaces.rest.ApiTags;

import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/machine-accuracy-reports")
@Tag(name = ApiTags.RECOGNITION_MODELS, description = ApiTags.RECOGNITION_MODELS_DESCRIPTION)
public class MachineAccuracyReportsController {
    private final RecognitionAttemptQueryService queries;
    private final RecognitionAttemptAssembler assembler;

    public MachineAccuracyReportsController(
            RecognitionAttemptQueryService queries, RecognitionAttemptAssembler assembler) {
        this.queries = queries;
        this.assembler = assembler;
    }

    @GetMapping
    public AccuracyBoardResource getAll(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication) {
        return assembler.toResource(
                queries.handle(new GetMachineAccuracyReportQuery(new ReportPeriod(from, to))));
    }
}
