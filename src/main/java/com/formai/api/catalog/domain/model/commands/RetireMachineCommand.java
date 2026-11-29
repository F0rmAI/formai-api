package com.formai.api.catalog.domain.model.commands;

import com.formai.api.catalog.domain.model.valueobjects.MachineId;

/**
 * RetireMachineCommand for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record RetireMachineCommand(MachineId machineId) {}
