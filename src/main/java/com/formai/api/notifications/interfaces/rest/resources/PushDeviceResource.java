package com.formai.api.notifications.interfaces.rest.resources;

import java.time.Instant;
import java.util.UUID;

public record PushDeviceResource(UUID id, Instant registeredAt) { }
