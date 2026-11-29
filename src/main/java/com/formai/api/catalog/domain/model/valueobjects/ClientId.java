package com.formai.api.catalog.domain.model.valueobjects;

import java.util.UUID;

public record ClientId(UUID value) {
    public ClientId {
        java.util.Objects.requireNonNull(value, "ClientId is required");
    }
}
