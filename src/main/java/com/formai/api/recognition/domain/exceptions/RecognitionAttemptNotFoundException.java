package com.formai.api.recognition.domain.exceptions;

/**
 * RecognitionAttemptNotFoundException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognitionAttemptNotFoundException extends RuntimeException {
    public RecognitionAttemptNotFoundException() {
        super("Recognition attempt was not found");
    }
}
