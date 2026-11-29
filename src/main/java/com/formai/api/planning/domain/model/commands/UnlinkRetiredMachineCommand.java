package com.formai.api.planning.domain.model.commands;

import com.formai.api.planning.domain.model.valueobjects.MachineId;

/**
 * UnlinkRetiredMachineCommand for the planning context.
 *
 * @author Gonzalo Quedena
 */
public record UnlinkRetiredMachineCommand(MachineId machineId) {}
