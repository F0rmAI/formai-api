package com.formai.api.recognition.domain.exceptions;

/**
 * MachineNotRecognizableException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class MachineNotRecognizableException extends RuntimeException {
    public MachineNotRecognizableException() {
        super("Machine is not available for recognition");
    }
}
