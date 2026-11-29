package com.formai.api.recognition.domain.model.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * ClientId for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record ClientId(UUID value) {
    public ClientId {
        Objects.requireNonNull(value, "ClientId is required");
    }
}
