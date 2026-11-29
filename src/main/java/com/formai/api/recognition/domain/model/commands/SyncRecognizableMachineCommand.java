package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.MachineId;

/**
 * SyncRecognizableMachineCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record SyncRecognizableMachineCommand(
        MachineId machineId, String name, String muscleGroup, boolean available) {}
