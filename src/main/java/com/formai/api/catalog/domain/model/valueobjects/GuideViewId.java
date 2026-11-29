package com.formai.api.catalog.domain.model.valueobjects;

import java.util.UUID;

public record GuideViewId(UUID value) {
    public GuideViewId {
        java.util.Objects.requireNonNull(value, "GuideViewId is required");
    }
}
