package com.formai.api.catalog.domain.services;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.entities.UsageGuide;
import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.queries.GetPublishedUsageGuideQuery;

import java.util.List;
import java.util.Optional;

/**
 * MachineQueryService for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface MachineQueryService {
    Optional<Machine> handle(GetMachineByIdQuery query);

    List<Machine> handle(GetMachinesQuery query);

    Optional<UsageGuide> handle(GetPublishedUsageGuideQuery query);
}
