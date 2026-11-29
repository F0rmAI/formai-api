package com.formai.api.catalog.domain.model.queries;

import com.formai.api.catalog.domain.model.valueobjects.MachineId;

/**
 * GetMachineByIdQuery for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record GetMachineByIdQuery(MachineId machineId) {}
