package com.formai.api.recognition.domain.model.commands;

import com.formai.api.recognition.domain.model.valueobjects.ClientId;
import com.formai.api.recognition.domain.model.valueobjects.MachineId;
import com.formai.api.recognition.domain.model.valueobjects.RecognitionAttemptId;

/**
 * CorrectRecognitionCommand for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public record CorrectRecognitionCommand(
        RecognitionAttemptId attemptId, ClientId clientId, MachineId correctMachineId) {}
