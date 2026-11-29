package com.formai.api.catalog.domain.repositories;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.domain.model.readmodels.GuideViewCount;
import com.formai.api.catalog.domain.model.valueobjects.*;

import java.util.List;

public interface GuideViewRepository {
    GuideView save(GuideView view);

    List<GuideViewCount> countByMachineIdsAndPeriod(
            List<MachineId> machineIds, List<ClientId> clientIds, ReportPeriod period);
}
