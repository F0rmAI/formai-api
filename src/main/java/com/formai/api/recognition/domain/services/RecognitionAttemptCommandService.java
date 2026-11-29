package com.formai.api.recognition.domain.services;

import com.formai.api.recognition.domain.model.aggregates.RecognitionAttempt;
import com.formai.api.recognition.domain.model.commands.ConfirmRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.CorrectRecognitionCommand;
import com.formai.api.recognition.domain.model.commands.RecognizeMachineCommand;
import com.formai.api.recognition.domain.model.commands.SelectMachineManuallyCommand;

import java.util.Optional;

/**
 * RecognitionAttemptCommandService for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public interface RecognitionAttemptCommandService {
    Optional<RecognitionAttempt> handle(RecognizeMachineCommand command);

    Optional<RecognitionAttempt> handle(SelectMachineManuallyCommand command);

    Optional<RecognitionAttempt> handle(ConfirmRecognitionCommand command);

    Optional<RecognitionAttempt> handle(CorrectRecognitionCommand command);

    Optional<RecognitionAttempt> handle(RecognizeMachineCommand command, byte[] photo);
}
