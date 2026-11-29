package com.formai.api.catalog.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * MachineResource for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record MachineResource(
        UUID id,
        String name,
        String muscleGroup,
        String status,
        List<String> referencePhotoUrls,
        UsageGuideResource usageGuide,
        GuideDraftResource guideDraft,
        Instant retiredAt) {}
