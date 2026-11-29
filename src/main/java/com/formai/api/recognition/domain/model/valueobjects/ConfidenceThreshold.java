package com.formai.api.recognition.domain.model.valueobjects;

import java.math.BigDecimal;

/**
 * ConfidenceThreshold for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record ConfidenceThreshold(BigDecimal value) {
    public ConfidenceThreshold {
        if (value == null
                || value.compareTo(BigDecimal.ZERO) <= 0
                || value.compareTo(BigDecimal.ONE) > 0)
            throw new com.formai.api.recognition.domain.exceptions
                    .InvalidConfidenceThresholdException();
    }
}
