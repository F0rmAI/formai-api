package com.formai.api.catalog.domain.model.entities;

import static org.assertj.core.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.*;

class GuideDraftTest {
    @Test
    void protectsCollectionsAndBounds() {
        var steps = new ArrayList<>(List.of("Paso"));
        var draft = new GuideDraft(steps, List.of("Error"), Instant.now());
        steps.clear();
        assertThat(draft.suggestedSteps()).containsExactly("Paso");
        assertThatThrownBy(() -> draft.suggestedSteps().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(
                        () ->
                                new GuideDraft(
                                        Collections.nCopies(5, "Paso"),
                                        List.of("Error"),
                                        Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(
                        () ->
                                new GuideDraft(
                                        List.of("Paso"),
                                        Collections.nCopies(3, "Error"),
                                        Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GuideDraft(List.of(" "), List.of("Error"), Instant.now()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GuideDraft(List.of("Paso"), List.of("Error"), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
