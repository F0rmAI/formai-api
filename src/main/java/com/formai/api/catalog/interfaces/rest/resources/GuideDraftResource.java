package com.formai.api.catalog.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;

public record GuideDraftResource(
        List<String> suggestedSteps, List<String> suggestedMistakes, Instant generatedAt) {}
