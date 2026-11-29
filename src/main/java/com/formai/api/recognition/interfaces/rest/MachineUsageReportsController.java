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
import java.util.List;

@RestController
@RequestMapping("/api/v1/machine-usage-reports")
@Tag(name = ApiTags.MACHINE_USAGE, description = ApiTags.MACHINE_USAGE_DESCRIPTION)
public class MachineUsageReportsController {
    private final RecognitionAttemptQueryService queries;
    private final RecognitionAttemptAssembler assembler;

    public MachineUsageReportsController(
            RecognitionAttemptQueryService queries, RecognitionAttemptAssembler assembler) {
        this.queries = queries;
        this.assembler = assembler;
    }

    @GetMapping
    public List<MachineUsageReportResource> getAll(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            Authentication authentication) {
        return queries
                .handle(
                        new GetMachineUsageReportQuery(
                                authentication.getName(), new ReportPeriod(from, to)))
                .stream()
                .map(assembler::toResource)
                .toList();
    }
}
