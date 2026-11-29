package com.formai.api.catalog.interfaces.rest.resources;

import java.time.Instant;
import java.util.UUID;

public record GuideViewResource(UUID machineId, Instant viewedAt) {}
