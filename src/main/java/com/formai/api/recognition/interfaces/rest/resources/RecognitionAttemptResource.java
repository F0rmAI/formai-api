package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionAttemptResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionAttemptResource(
        UUID id,
        String result,
        UUID machineId,
        String machineName,
        BigDecimal confidence,
        boolean uncertain,
        List<PredictionResource> candidates,
        Instant attemptedAt) {}
