package com.formai.api.planning.interfaces.rest.resources;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record ClientLoadsResource(@NotNull UUID clientId,
                                  @NotNull List<@Valid @NotNull AssignedLoadResource> loads) { }
