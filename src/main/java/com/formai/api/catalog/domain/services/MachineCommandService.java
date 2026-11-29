package com.formai.api.catalog.domain.services;

import com.formai.api.catalog.domain.model.aggregates.Machine;
import com.formai.api.catalog.domain.model.commands.PublishMachineCommand;
import com.formai.api.catalog.domain.model.commands.RegisterMachineCommand;
import com.formai.api.catalog.domain.model.commands.RetireMachineCommand;
import com.formai.api.catalog.domain.model.commands.UpdateUsageGuideCommand;

import java.util.Optional;

/**
 * MachineCommandService for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public interface MachineCommandService {
    Optional<Machine> handle(
            com.formai.api.catalog.domain.model.commands.GenerateGuideDraftCommand command);

    void handle(com.formai.api.catalog.domain.model.commands.DiscardGuideDraftCommand command);

    Optional<Machine> handle(RegisterMachineCommand command);

    Optional<Machine> handle(UpdateUsageGuideCommand command);

    Optional<Machine> handle(PublishMachineCommand command);

    Optional<Machine> handle(RetireMachineCommand command);
}
