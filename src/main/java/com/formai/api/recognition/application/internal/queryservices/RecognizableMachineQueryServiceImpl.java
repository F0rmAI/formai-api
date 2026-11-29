package com.formai.api.recognition.application.internal.queryservices;

import com.formai.api.recognition.application.internal.outboundservices.acl.ExternalCatalogService;
import com.formai.api.recognition.domain.model.aggregates.RecognizableMachine;
import com.formai.api.recognition.domain.model.commands.SyncRecognizableMachineCommand;
import com.formai.api.recognition.domain.model.queries.GetRecognizableMachinesQuery;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.repositories.RecognizableMachineRepository;
import com.formai.api.recognition.domain.services.RecognizableMachineCommandService;
import com.formai.api.recognition.domain.services.RecognizableMachineQueryService;

import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;

/**
 * RecognizableMachineQueryServiceImpl for the recognition context.
 *
 * @author Gonzalo Quedena
 */
@Service
public class RecognizableMachineQueryServiceImpl implements RecognizableMachineQueryService {
    private final RecognizableMachineRepository repository;
    private final ExternalCatalogService catalog;
    private final RecognizableMachineCommandService commands;

    public RecognizableMachineQueryServiceImpl(
            RecognizableMachineRepository repository,
            ExternalCatalogService catalog,
            RecognizableMachineCommandService commands) {
        this.repository = repository;
        this.catalog = catalog;
        this.commands = commands;
    }

    public List<RecognizableMachine> findAllByIds(List<MachineId> ids) {
        return repository.findAllByIds(ids);
    }

    public List<RecognizableMachine> handle(GetRecognizableMachinesQuery query) {
        // Repair missed publication events from catalog's authoritative snapshot.
        var published = catalog.fetchPublishedMachines();
        var publishedIds =
                published.stream()
                        .map(m -> new MachineId(m.machineId()))
                        .collect(java.util.stream.Collectors.toSet());
        repository.findAllAvailable().stream()
                .filter(m -> !publishedIds.contains(m.getId()))
                .forEach(
                        m ->
                                commands.handle(
                                        new SyncRecognizableMachineCommand(
                                                m.getId(),
                                                m.getName(),
                                                m.getMuscleGroup(),
                                                false)));
        var local =
                repository.findAllByIds(
                        published.stream().map(m -> new MachineId(m.machineId())).toList());
        var byId = new HashMap<MachineId, RecognizableMachine>();
        local.forEach(m -> byId.put(m.getId(), m));
        return published.stream()
                .map(
                        m -> {
                            var id = new MachineId(m.machineId());
                            var current = byId.get(id);
                            if (current != null
                                    && current.getAvailable()
                                    && current.getName().equals(m.name())
                                    && current.getMuscleGroup().equals(m.muscleGroup()))
                                return current;
                            return commands.handle(
                                            new SyncRecognizableMachineCommand(
                                                    id, m.name(), m.muscleGroup(), true))
                                    .orElseThrow();
                        })
                .toList();
    }
}
