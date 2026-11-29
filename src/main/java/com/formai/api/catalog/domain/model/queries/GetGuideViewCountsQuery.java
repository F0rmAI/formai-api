package com.formai.api.catalog.domain.model.queries;

import com.formai.api.catalog.domain.model.valueobjects.*;

import java.util.List;

public record GetGuideViewCountsQuery(
        List<MachineId> machineIds, List<ClientId> clientIds, ReportPeriod period) {}
