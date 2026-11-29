package com.formai.api.recognition.application.internal.queryservices;

import com.formai.api.recognition.application.internal.outboundservices.acl.*;
import com.formai.api.recognition.domain.model.aggregates.*;
import com.formai.api.recognition.domain.model.queries.*;
import com.formai.api.recognition.domain.model.readmodels.*;
import com.formai.api.recognition.domain.model.valueobjects.*;
import com.formai.api.recognition.domain.repositories.*;
import com.formai.api.recognition.domain.services.*;

import org.springframework.stereotype.Service;

import java.math.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class RecognitionAttemptQueryServiceImpl implements RecognitionAttemptQueryService {
    private final RecognitionAttemptRepository repository;
    private final ExternalClientsService clients;
    private final ExternalCatalogService catalog;
    private final RecognizableMachineRepository machines;
    private final RecognizableMachineQueryService recognizable;
    private final RecognitionModelRepository models;

    public RecognitionAttemptQueryServiceImpl(
            RecognitionAttemptRepository repository,
            ExternalClientsService clients,
            ExternalCatalogService catalog,
            RecognizableMachineRepository machines,
            RecognizableMachineQueryService recognizable,
            RecognitionModelRepository models) {
        this.repository = repository;
        this.clients = clients;
        this.catalog = catalog;
        this.machines = machines;
        this.recognizable = recognizable;
        this.models = models;
    }

    public Optional<RecognitionAttempt> handle(GetRecognitionAttemptByIdQuery query) {
        return repository.findByIdAndClientId(query.attemptId(), query.clientId());
    }

    public List<MachineUsageReport> handle(GetMachineUsageReportQuery query) {
        var clientIds = clients.fetchClientIdsOfTrainer(query.holderId());
        if (clientIds.isEmpty()) return List.of();
        var current = recognizable.handle(new GetRecognizableMachinesQuery(true));
        var tallies = repository.tallyByMachine(clientIds, query.period());
        var allIds = new LinkedHashSet<MachineId>();
        current.forEach(m -> allIds.add(m.getId()));
        tallies.forEach(t -> allIds.add(t.machineId()));
        // Include retired machines whose only activity in this period is a guide view.
        // Catalog counts all scoped views when the machine filter is absent.
        var views = catalog.fetchGuideViewCounts(List.of(), clientIds, query.period());
        views.forEach(v -> allIds.add(v.machineId()));
        var byId = descriptions(current, allIds);
        var counts =
                tallies.stream()
                        .collect(
                                Collectors.toMap(
                                        RecognitionTally::machineId,
                                        RecognitionTally::recognitions));
        var plays =
                views.stream()
                        .collect(
                                Collectors.toMap(GuideViewTally::machineId, GuideViewTally::views));
        return allIds.stream()
                .filter(id -> counts.getOrDefault(id, 0) > 0 || plays.getOrDefault(id, 0) > 0)
                .filter(byId::containsKey)
                .map(
                        id -> {
                            var m = byId.get(id);
                            return new MachineUsageReport(
                                    id,
                                    m.getName(),
                                    m.getMuscleGroup(),
                                    counts.getOrDefault(id, 0),
                                    plays.getOrDefault(id, 0),
                                    m.getStability());
                        })
                .sorted(Comparator.comparing(MachineUsageReport::machineName))
                .toList();
    }

    public AccuracyBoard handle(GetMachineAccuracyReportQuery query) {
        var current = recognizable.handle(new GetRecognizableMachinesQuery(true));
        var tallies = repository.tallyAllByMachine(query.period());
        var ids = new LinkedHashSet<MachineId>();
        current.forEach(m -> ids.add(m.getId()));
        tallies.forEach(t -> ids.add(t.machineId()));
        var byId = descriptions(current, ids);
        var counts =
                tallies.stream()
                        .collect(
                                Collectors.toMap(RecognitionTally::machineId, Function.identity()));
        var rows =
                ids.stream()
                        .filter(byId::containsKey)
                        .filter(id -> counts.containsKey(id) && counts.get(id).recognitions() > 0)
                        .map(
                                id -> {
                                    var m = byId.get(id);
                                    var t =
                                            counts.getOrDefault(
                                                    id, new RecognitionTally(id, 0, 0, 0));
                                    BigDecimal rate =
                                            BigDecimal.valueOf(100L * t.confirmedHits())
                                                    .divide(
                                                            BigDecimal.valueOf(t.recognitions()),
                                                            2,
                                                            RoundingMode.HALF_UP);
                                    boolean improve = rate.compareTo(BigDecimal.valueOf(80)) < 0;
                                    return new MachineAccuracyReport(
                                            id,
                                            m.getName(),
                                            m.getMuscleGroup(),
                                            t.recognitions(),
                                            rate,
                                            t.corrections(),
                                            improve,
                                            improve
                                                    ? "Sumar fotos de referencia y reentrenar el"
                                                            + " modelo"
                                                    : null);
                                })
                        .sorted(Comparator.comparing(MachineAccuracyReport::machineName))
                        .toList();
        return new AccuracyBoard(
                models.findById(RecognitionModel.DEFAULT_ID).orElse(null), current.size(), rows);
    }

    private Map<MachineId, RecognizableMachine> descriptions(
            List<RecognizableMachine> current, Set<MachineId> ids) {
        var result = new HashMap<MachineId, RecognizableMachine>();
        machines.findAllByIds(List.copyOf(ids)).forEach(m -> result.put(m.getId(), m));
        current.forEach(m -> result.put(m.getId(), m));
        return result;
    }
}
