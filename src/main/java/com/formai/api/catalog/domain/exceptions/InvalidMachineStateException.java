package com.formai.api.catalog.domain.exceptions;

/**
 * InvalidMachineStateException for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class InvalidMachineStateException extends RuntimeException {
    public InvalidMachineStateException() {
        super("Operation is not allowed in the current machine state");
    }
}
