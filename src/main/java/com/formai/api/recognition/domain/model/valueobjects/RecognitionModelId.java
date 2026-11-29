package com.formai.api.recognition.domain.model.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * RecognitionModelId for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognitionModelId(UUID value) {
    public RecognitionModelId {
        Objects.requireNonNull(value, "RecognitionModelId is required");
    }
}
