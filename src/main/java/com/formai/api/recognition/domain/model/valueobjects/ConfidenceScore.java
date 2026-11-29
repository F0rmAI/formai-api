package com.formai.api.recognition.domain.model.valueobjects;

import java.math.BigDecimal;

/**
 * ConfidenceScore for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record ConfidenceScore(BigDecimal value) {
    public ConfidenceScore {
        if (value == null
                || value.compareTo(BigDecimal.ZERO) < 0
                || value.compareTo(BigDecimal.ONE) > 0)
            throw new IllegalArgumentException("Confidence must be between zero and one");
    }
}
