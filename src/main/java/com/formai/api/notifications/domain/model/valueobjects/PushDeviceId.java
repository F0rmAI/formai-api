package com.formai.api.notifications.domain.model.valueobjects;

import java.util.UUID;

public record PushDeviceId(UUID value) {

    public PushDeviceId {
        if (value == null) {
            throw new IllegalArgumentException("Push device id must not be null");
        }
    }
}
