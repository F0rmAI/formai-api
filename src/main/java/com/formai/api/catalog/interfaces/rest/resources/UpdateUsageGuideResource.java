package com.formai.api.catalog.interfaces.rest.resources;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * UpdateUsageGuideResource for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record UpdateUsageGuideResource(
        @NotNull @Size(max = 4) List<@Valid CreateKeyStepResource> keySteps,
        @NotNull @Size(max = 2) List<@NotBlank @Size(max = 1000) String> commonMistakes) {}
