package com.formai.api.recognition.domain.exceptions;

/**
 * InvalidConfidenceThresholdException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class InvalidConfidenceThresholdException extends RuntimeException {
    public InvalidConfidenceThresholdException() {
        super("Confidence threshold must be greater than zero and at most one");
    }
}
