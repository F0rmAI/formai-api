package com.formai.api.catalog.domain.model.valueobjects;

/**
 * MachineName for the catalog context.
 *
 * @author Gonzalo Quedena
 */
public record MachineName(String value) {
    public MachineName {
        if (value == null || value.isBlank() || value.strip().length() > 120)
            throw new IllegalArgumentException("Invalid MachineName");
        value = value.strip();
    }
}
