package com.formai.api.recognition.interfaces.rest.transform;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;
import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.MachinePhoto;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;
import com.formai.api.recognition.interfaces.rest.resources.CreateRecognitionAttemptResource;
import com.formai.api.recognition.interfaces.rest.resources.CreateRecognitionCorrectionResource;
import com.formai.api.recognition.interfaces.rest.resources.PredictionResource;
import com.formai.api.recognition.interfaces.rest.resources.RecognitionAttemptResource;
import com.formai.api.recognition.interfaces.rest.resources.SelectMachineResource;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;

/**
 * RecognitionAttemptAssembler for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Component
public class RecognitionAttemptAssembler {
    public com.formai.api.recognition.interfaces.rest.resources.MachineUsageReportResource
            toResource(
                    com.formai.api.recognition.domain.model.readmodels.MachineUsageReport report) {
        return new com.formai.api.recognition.interfaces.rest.resources.MachineUsageReportResource(
                report.machineId().value(),
                report.machineName(),
                report.muscleGroup(),
                report.recognitions(),
                report.guideViews(),
                report.stability().name());
    }

    public com.formai.api.recognition.interfaces.rest.resources.AccuracyBoardResource toResource(
            com.formai.api.recognition.domain.model.readmodels.AccuracyBoard board) {
        var active =
                board.model() == null
                        ? Optional
                                .<com.formai.api.recognition.domain.model.entities.ModelVersion>
                                        empty()
                        : board.model().activeVersion();
        return new com.formai.api.recognition.interfaces.rest.resources.AccuracyBoardResource(
                active.map(com.formai.api.recognition.domain.model.entities.ModelVersion::getNumber)
                        .orElse(null),
                active.map(v -> v.getMetrics().topOneAccuracy()).orElse(null),
                active.map(v -> v.getMetrics().topThreeAccuracy()).orElse(null),
                board.recognizableMachines(),
                board.machines().stream()
                        .map(
                                m ->
                                        new com.formai.api.recognition.interfaces.rest.resources
                                                .MachineAccuracyReportResource(
                                                m.machineId().value(),
                                                m.machineName(),
                                                m.muscleGroup(),
                                                m.recognitions(),
                                                m.hitRate(),
                                                m.corrections(),
                                                m.improvementCandidate(),
                                                m.suggestedAction()))
                        .toList());
    }

    private final RecognizableMachineQueryService machines;

    public RecognitionAttemptAssembler(RecognizableMachineQueryService machines) {
        this.machines = machines;
    }

    public RecognizeMachineCommand toCommand(
            UUID clientId, CreateRecognitionAttemptResource resource) {
        return new RecognizeMachineCommand(
                new ClientId(clientId), new MachinePhoto(null, resource.reuseAuthorized()));
    }

    public SelectMachineManuallyCommand toCommand(UUID clientId, SelectMachineResource resource) {
        return new SelectMachineManuallyCommand(
                new ClientId(clientId), new MachineId(resource.machineId()));
    }

    public CorrectRecognitionCommand toCommand(
            UUID id, UUID clientId, CreateRecognitionCorrectionResource resource) {
        return new CorrectRecognitionCommand(
                new RecognitionAttemptId(id),
                new ClientId(clientId),
                new MachineId(resource.correctMachineId()));
    }

    public RecognitionAttemptResource toResource(RecognitionAttempt attempt) {
        var ids = new ArrayList<MachineId>();
        attempt.getPredictions().forEach(p -> ids.add(p.machineId()));
        if (attempt.getChosenMachineId() != null) ids.add(attempt.getChosenMachineId());
        var names = new HashMap<MachineId, String>();
        machines.findAllByIds(ids).forEach(m -> names.put(m.getId(), m.getName()));
        var chosen = attempt.getChosenMachineId();
        var confidence =
                attempt.getPredictions().stream()
                        .filter(p -> p.machineId().equals(chosen))
                        .map(p -> p.confidence().value())
                        .findFirst()
                        .orElse(null);
        return new RecognitionAttemptResource(
                attempt.getId().value(),
                attempt.getResult().name(),
                chosen == null ? null : chosen.value(),
                names.get(chosen),
                confidence,
                attempt.isUncertain(),
                attempt.topThree().stream()
                        .map(
                                p ->
                                        new PredictionResource(
                                                p.machineId().value(),
                                                names.get(p.machineId()),
                                                p.confidence().value()))
                        .toList(),
                attempt.getAttemptedAt());
    }
}
