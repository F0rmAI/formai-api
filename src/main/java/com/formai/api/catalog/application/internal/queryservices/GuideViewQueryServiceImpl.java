package com.formai.api.catalog.application.internal.queryservices;

import com.formai.api.catalog.domain.model.queries.GetGuideViewCountsQuery;
import com.formai.api.catalog.domain.model.readmodels.GuideViewCount;
import com.formai.api.catalog.domain.repositories.GuideViewRepository;
import com.formai.api.catalog.domain.services.GuideViewQueryService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class GuideViewQueryServiceImpl implements GuideViewQueryService {
    private final GuideViewRepository repository;

    public GuideViewQueryServiceImpl(GuideViewRepository repository) {
        this.repository = repository;
    }

    public List<GuideViewCount> handle(GetGuideViewCountsQuery query) {
        if (query.clientIds().isEmpty()) return List.of();
        return repository.countByMachineIdsAndPeriod(
                query.machineIds(), query.clientIds(), query.period());
    }
}
