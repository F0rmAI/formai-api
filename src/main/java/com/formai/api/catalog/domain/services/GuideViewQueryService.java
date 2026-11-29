package com.formai.api.catalog.domain.services;

import com.formai.api.catalog.domain.model.queries.GetGuideViewCountsQuery;
import com.formai.api.catalog.domain.model.readmodels.GuideViewCount;

import java.util.*;

public interface GuideViewQueryService {
    List<GuideViewCount> handle(GetGuideViewCountsQuery command);
}
