package com.formai.api.catalog.interfaces.rest.resources;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * UsageGuideResource for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record UsageGuideResource(
        UUID machineId,
        String animationUrl,
        int animationSeconds,
        List<KeyStepResource> keySteps,
        List<String> commonMistakes,
        boolean reviewed,
        Instant reviewedAt) {}
