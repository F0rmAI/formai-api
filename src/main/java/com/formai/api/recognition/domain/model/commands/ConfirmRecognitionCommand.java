package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;

/**
 * ConfirmRecognitionCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record ConfirmRecognitionCommand(RecognitionAttemptId attemptId, ClientId clientId) {}
