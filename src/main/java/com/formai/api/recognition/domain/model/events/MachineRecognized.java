package com.formai.api.recognition.domain.model.events;

import java.util.UUID;

/**
 * MachineRecognized for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record MachineRecognized(UUID attemptId, UUID clientId, UUID machineId, String result) {}
