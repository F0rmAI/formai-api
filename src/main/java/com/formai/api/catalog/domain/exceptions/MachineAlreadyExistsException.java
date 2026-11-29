package com.formai.api.catalog.domain.exceptions;

/**
 * MachineAlreadyExistsException for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class MachineAlreadyExistsException extends RuntimeException {
    public MachineAlreadyExistsException() {
        super("Machine name already exists");
    }
}
