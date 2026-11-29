package com.formai.api.catalog.domain.model.events;

import java.util.UUID;

/**
 * MachinePublished for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record MachinePublished(UUID machineId, String name, String muscleGroup) {}
