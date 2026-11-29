package com.formai.api.recognition.interfaces.rest.resources;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * CreateRecognitionCorrectionResource for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record CreateRecognitionCorrectionResource(@NotNull UUID correctMachineId) {}
