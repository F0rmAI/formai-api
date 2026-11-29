package com.formai.api.catalog.application.acl;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.valueobjects.MachineId;
import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;
import com.formai.api.catalog.domain.services.MachineQueryService;
import com.formai.api.catalog.interfaces.acl.CatalogContextFacade;
import com.formai.api.shared.contracts.catalog.PublishedMachine;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * CatalogContextFacadeImpl for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Service
public class CatalogContextFacadeImpl implements CatalogContextFacade {
    private final MachineQueryService queries;
    private final com.formai.api.catalog.domain.services.GuideViewQueryService views;

    public CatalogContextFacadeImpl(
            MachineQueryService queries,
            com.formai.api.catalog.domain.services.GuideViewQueryService views) {
        this.queries = queries;
        this.views = views;
    }

    public List<com.formai.api.shared.contracts.catalog.GuideViewCountSummary> fetchGuideViewCounts(
            com.formai.api.shared.contracts.catalog.GuideViewCountRequest request) {
        return views
                .handle(
                        new com.formai.api.catalog.domain.model.queries.GetGuideViewCountsQuery(
                                request.machineIds().stream().map(MachineId::new).toList(),
                                request.clientIds().stream()
                                        .map(
                                                com.formai.api.catalog.domain.model.valueobjects
                                                                .ClientId
                                                        ::new)
                                        .toList(),
                                new com.formai.api.catalog.domain.model.valueobjects.ReportPeriod(
                                        request.from(), request.to())))
                .stream()
                .map(
                        v ->
                                new com.formai.api.shared.contracts.catalog.GuideViewCountSummary(
                                        v.machineId().value(), v.views()))
                .toList();
    }

    public boolean isMachinePublished(UUID machineId) {
        return queries.handle(new GetMachineByIdQuery(new MachineId(machineId)))
                .filter(Machine::isPublished)
                .isPresent();
    }

    public List<PublishedMachine> fetchPublishedMachines() {
        return queries.handle(new GetMachinesQuery(Optional.of(MachineStatus.PUBLISHED))).stream()
                .filter(Machine::isPublished)
                .map(
                        m ->
                                new PublishedMachine(
                                        m.getId().value(),
                                        m.getName().value(),
                                        m.getMuscleGroup().value()))
                .toList();
    }
}
