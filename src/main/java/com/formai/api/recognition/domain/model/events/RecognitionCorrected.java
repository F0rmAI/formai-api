package com.formai.api.recognition.domain.model.events;

import java.util.UUID;

/**
 * RecognitionCorrected for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionCorrected(UUID attemptId, UUID correctMachineId) {}
