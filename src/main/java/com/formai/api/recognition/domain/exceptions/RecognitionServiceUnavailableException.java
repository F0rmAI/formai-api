package com.formai.api.recognition.domain.exceptions;

/**
 * RecognitionServiceUnavailableException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class RecognitionServiceUnavailableException extends RuntimeException {
    public RecognitionServiceUnavailableException() {
        super("Recognition service is currently unavailable");
    }
}
