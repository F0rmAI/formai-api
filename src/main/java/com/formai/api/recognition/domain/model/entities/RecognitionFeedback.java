package com.formai.api.recognition.domain.model.entities;

import com.formai.api.recognition.domain.model.valueobjects.MachineId;

import java.time.Instant;
import java.util.Optional;

/**
 * RecognitionFeedback for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionFeedback(
        boolean wasCorrect, Optional<MachineId> correctedMachineId, Instant givenAt) {}
