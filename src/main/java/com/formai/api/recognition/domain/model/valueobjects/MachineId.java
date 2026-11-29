package com.formai.api.recognition.domain.model.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * MachineId for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record MachineId(UUID value) {
    public MachineId {
        Objects.requireNonNull(value, "MachineId is required");
    }
}
