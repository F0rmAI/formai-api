package com.formai.api.recognition.domain.model.valueobjects;

import java.math.BigDecimal;

/**
 * AccuracyMetrics for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record AccuracyMetrics(BigDecimal topOneAccuracy, BigDecimal topThreeAccuracy) {
    public AccuracyMetrics {
        if (topOneAccuracy == null
                || topThreeAccuracy == null
                || topOneAccuracy.signum() < 0
                || topThreeAccuracy.compareTo(BigDecimal.valueOf(100)) > 0
                || topOneAccuracy.compareTo(topThreeAccuracy) > 0)
            throw new IllegalArgumentException("Invalid accuracy percentages");
    }
}
