package com.formai.api.catalog.domain.model.valueobjects;

import java.time.Instant;
import java.util.Objects;

/**
 * ReviewDecision for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record ReviewDecision(String reviewerHolderId, Instant decidedAt) {
    public ReviewDecision {
        Objects.requireNonNull(reviewerHolderId);
        Objects.requireNonNull(decidedAt);
    }
}
