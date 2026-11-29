package com.formai.api.catalog.domain.model.entities;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

public record GuideDraft(
        List<String> suggestedSteps, List<String> suggestedMistakes, Instant generatedAt) {
    public GuideDraft {
        if (suggestedSteps == null
                || suggestedMistakes == null
                || generatedAt == null
                || suggestedSteps.isEmpty()
                || suggestedSteps.size() > 4
                || suggestedMistakes.isEmpty()
                || suggestedMistakes.size() > 2
                || Stream.concat(suggestedSteps.stream(), suggestedMistakes.stream())
                        .anyMatch(s -> s == null || s.isBlank() || s.length() > 1000))
            throw new IllegalArgumentException("Invalid guide draft");
        suggestedSteps = List.copyOf(suggestedSteps);
        suggestedMistakes = List.copyOf(suggestedMistakes);
    }
}
