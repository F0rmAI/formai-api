package com.formai.api.catalog.domain.services;

import com.formai.api.catalog.domain.model.aggregates.GuideView;
import com.formai.api.catalog.domain.model.commands.RecordGuideViewCommand;

import java.util.*;

public interface GuideViewCommandService {
    Optional<GuideView> handle(RecordGuideViewCommand command);
}
