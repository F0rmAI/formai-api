package com.formai.api.recognition.interfaces.rest.resources;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * RecognitionModelResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionModelResource(
        UUID id,
        BigDecimal confidenceThreshold,
        Integer activeVersion,
        List<ModelVersionResource> versions) {}
