package com.formai.api.catalog.interfaces.rest.resources;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * CreateKeyStepResource for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record CreateKeyStepResource(
        @NotBlank @Size(max = 1000) String text, boolean requiresSupervision) {}
