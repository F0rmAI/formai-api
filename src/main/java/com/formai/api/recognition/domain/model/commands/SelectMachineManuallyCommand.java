package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;

/**
 * SelectMachineManuallyCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record SelectMachineManuallyCommand(ClientId clientId, MachineId machineId) {}
