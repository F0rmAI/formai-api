package com.formai.api.recognition.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * SelectMachineResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record SelectMachineResource(@NotNull UUID machineId) {}
