package com.formai.api.catalog.infrastructure.persistence.repositories;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.domain.model.readmodels.GuideViewCount;
import com.formai.api.catalog.domain.model.valueobjects.*;
import com.formai.api.catalog.domain.repositories.GuideViewRepository;
import com.formai.api.catalog.infrastructure.persistence.transform.GuideViewJpaMapper;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public class GuideViewRepositoryImpl implements GuideViewRepository {
    private final GuideViewJpaRepository jpa;
    private final GuideViewJpaMapper mapper;

    public GuideViewRepositoryImpl(GuideViewJpaRepository jpa, GuideViewJpaMapper mapper) {
        this.jpa = jpa;
        this.mapper = mapper;
    }

    @Transactional
    public GuideView save(GuideView view) {
        return mapper.toDomain(jpa.save(mapper.toEntity(view)));
    }

    public List<GuideViewCount> countByMachineIdsAndPeriod(
            List<MachineId> machines, List<ClientId> clients, ReportPeriod period) {
        if (clients.isEmpty()) return List.of();
        return (machines.isEmpty()
                        ? jpa.countAllViews(
                                clients.stream().map(ClientId::value).toList(),
                                period.start(),
                                period.endExclusive())
                        : jpa.countViews(
                                machines.stream().map(MachineId::value).toList(),
                                clients.stream().map(ClientId::value).toList(),
                                period.start(),
                                period.endExclusive()))
                .stream()
                        .map(
                                c ->
                                        new GuideViewCount(
                                                new MachineId(c.getMachineId()),
                                                Math.toIntExact(c.getViews())))
                        .toList();
    }
}
