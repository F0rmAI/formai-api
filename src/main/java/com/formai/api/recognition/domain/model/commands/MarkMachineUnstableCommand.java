package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.MachineId;

public record MarkMachineUnstableCommand(MachineId machineId) {}
