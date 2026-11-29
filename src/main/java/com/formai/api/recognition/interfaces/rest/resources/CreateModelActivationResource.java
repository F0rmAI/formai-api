package com.formai.api.recognition.interfaces.rest.resources;

import jakarta.validation.constraints.Min;

/**
 * CreateModelActivationResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record CreateModelActivationResource(@Min(1) int versionNumber) {}
