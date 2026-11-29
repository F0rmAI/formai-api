package com.formai.api.shared.contracts.catalog;

import java.util.UUID;

/**
 * PublishedMachine for the shared context.
 *
 * @author Gonzalo Quedena
 */
public record PublishedMachine(UUID machineId, String name, String muscleGroup) {}
