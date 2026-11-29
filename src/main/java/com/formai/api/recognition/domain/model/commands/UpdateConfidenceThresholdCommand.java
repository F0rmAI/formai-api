package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.ConfidenceThreshold;

/**
 * UpdateConfidenceThresholdCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record UpdateConfidenceThresholdCommand(ConfidenceThreshold threshold) {}
