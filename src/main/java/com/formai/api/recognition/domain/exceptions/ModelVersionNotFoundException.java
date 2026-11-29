package com.formai.api.recognition.domain.exceptions;

/**
 * ModelVersionNotFoundException for the recognition context.
 *
 * @author Gonzalo Quedena
 */
public class ModelVersionNotFoundException extends RuntimeException {
    public ModelVersionNotFoundException() {
        super("Recognition model or version was not found");
    }
}
