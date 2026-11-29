package com.formai.api.catalog.domain.exceptions;

/**
 * MachineNotFoundException for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public class MachineNotFoundException extends RuntimeException {
    public MachineNotFoundException() {
        super("Machine was not found");
    }
}
