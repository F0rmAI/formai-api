package com.formai.api.catalog.domain.model.valueobjects;

import java.util.Objects;
import java.util.UUID;

/**
 * MachineId for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record MachineId(UUID value) {
    public MachineId {
        Objects.requireNonNull(value, "MachineId is required");
    }
}
