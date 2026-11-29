package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.AccuracyMetrics;

import java.time.Instant;

/**
 * RegisterModelVersionCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record RegisterModelVersionCommand(int number, AccuracyMetrics metrics, Instant trainedAt) {}
