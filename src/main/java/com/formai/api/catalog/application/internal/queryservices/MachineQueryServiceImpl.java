package com.formai.api.catalog.application.internal.queryservices;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.entities.UsageGuide;
import com.formai.api.catalog.domain.model.queries.GetMachineByIdQuery;
import com.formai.api.catalog.domain.model.queries.GetMachinesQuery;
import com.formai.api.catalog.domain.model.queries.GetPublishedUsageGuideQuery;
import com.formai.api.catalog.domain.repositories.MachineRepository;
import com.formai.api.catalog.domain.services.MachineQueryService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * MachineQueryServiceImpl for the catalog context.
 *
 * @author Gonzalo Quedena
 */
@Service
@Transactional(readOnly = true)
public class MachineQueryServiceImpl implements MachineQueryService {
    private final MachineRepository repository;

    public MachineQueryServiceImpl(MachineRepository repository) {
        this.repository = repository;
    }

    public Optional<Machine> handle(GetMachineByIdQuery query) {
        return repository.findById(query.machineId());
    }

    public List<Machine> handle(GetMachinesQuery query) {
        return repository.findAllByStatus(query.status());
    }

    public Optional<UsageGuide> handle(GetPublishedUsageGuideQuery query) {
        return repository
                .findById(query.machineId())
                .filter(Machine::isPublished)
                .map(Machine::getUsageGuide);
    }
}
