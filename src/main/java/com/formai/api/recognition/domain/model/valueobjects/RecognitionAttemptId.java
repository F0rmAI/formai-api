package com.formai.api.recognition.domain.model.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * RecognitionAttemptId for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionAttemptId(UUID value) {
    public RecognitionAttemptId {
        Objects.requireNonNull(value, "RecognitionAttemptId is required");
    }
}
