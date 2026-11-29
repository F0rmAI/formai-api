package com.formai.api.catalog.domain.model.commands;

import com.formai.api.catalog.domain.model.valueobjects.MachineId;

/**
 * PublishMachineCommand for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record PublishMachineCommand(MachineId machineId, String reviewerHolderId) {}
