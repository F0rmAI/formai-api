package com.formai.api.recognition.interfaces.rest.resources;

import java.util.UUID;

/**
 * RecognizableMachineResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RecognizableMachineResource(
        UUID machineId, String name, String muscleGroup, String stability) {}
