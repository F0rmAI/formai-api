package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * ModelVersionResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record ModelVersionResource(
        int number,
        String status,
        BigDecimal topOneAccuracy,
        BigDecimal topThreeAccuracy,
        Instant trainedAt) {}
