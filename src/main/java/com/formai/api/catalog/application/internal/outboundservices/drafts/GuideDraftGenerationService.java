package com.formai.api.catalog.application.internal.outboundservices.drafts;

import com.formai.api.catalog.domain.model.entities.GuideDraft;

public interface GuideDraftGenerationService {
    GuideDraft draft(String machineName, String muscleGroup);
}
