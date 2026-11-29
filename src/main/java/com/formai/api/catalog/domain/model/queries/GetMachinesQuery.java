package com.formai.api.catalog.domain.model.queries;

import com.formai.api.catalog.domain.model.valueobjects.MachineStatus;

import java.util.Optional;

/**
 * GetMachinesQuery for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record GetMachinesQuery(Optional<MachineStatus> status) {}
